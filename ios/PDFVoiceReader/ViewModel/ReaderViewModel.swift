import Combine
import Foundation

// All state is changed on the main thread only; background work hops back with DispatchQueue.main.
final class ReaderViewModel: ObservableObject {
    let engine = SpeechEngine()
    let sleepTimer = SleepTimer()
    @Published var title = ""
    @Published var totalPages = 0
    @Published var loadedPages = 0
    @Published var loading = false
    @Published var errorMessage: String?
    @Published var chunks = [Chunk]()
    @Published var library: [LibraryEntry]

    private let audioSessionObserver: AudioSessionObserver
    private var nowPlaying: NowPlayingController!
    private let files: PdfFileStore
    private let store: LibraryStore
    private var extractionTask: Task<Void, Never>?
    private var loadID = 0
    private var started = false
    private var pendingRestore: LibraryEntry?
    private var currentFileName: String?
    private var lastObservedIndex = 0
    private var lastSavedAt = Date.distantPast
    private var cancellables = Set<AnyCancellable>()

    init(store: LibraryStore = .appDefault(), files: PdfFileStore = .appDefault()) {
        self.store = store
        self.files = files
        library = store.load()
        audioSessionObserver = AudioSessionObserver(engine: engine)
        engine.objectWillChange
            .sink { [weak self] _ in
                self?.objectWillChange.send()
                DispatchQueue.main.async { self?.engineChanged() }
            }
            .store(in: &cancellables)
        sleepTimer.objectWillChange
            .sink { [weak self] _ in self?.objectWillChange.send() }
            .store(in: &cancellables)
        nowPlaying = NowPlayingController(
            engine: engine,
            onNextPage: { [weak self] in self?.nextPage() },
            onPreviousPage: { [weak self] in self?.previousPage() }
        )
    }

    var currentPage: Int {
        chunks.indices.contains(engine.currentIndex) ? chunks[engine.currentIndex].page : 0
    }

    var currentText: String {
        chunks.indices.contains(engine.currentIndex) ? chunks[engine.currentIndex].text : ""
    }

    var sleepTimerText: String? {
        guard let seconds = sleepTimer.remainingSeconds else { return nil }
        return SleepTimerLabel.remaining(Int64(seconds) * 1000)
    }

    func openExternal(url: URL) {
        do {
            let fileName = try files.importFile(from: url)
            // A copy that iOS placed in the app Inbox is no longer needed.
            if url.path.contains("/Documents/Inbox/") {
                try? FileManager.default.removeItem(at: url)
            }
            load(fileName: fileName, displayName: url.deletingPathExtension().lastPathComponent)
        } catch {
            errorMessage = "Could not open this PDF"
        }
    }

    func openEntry(_ entry: LibraryEntry) {
        load(fileName: entry.fileName, displayName: entry.name)
    }

    func togglePlay() {
        if engine.playing {
            engine.pause()
            savePosition()
        } else {
            engine.play()
        }
    }

    func nextPage() {
        engine.skip(toIndex: PageNavigator.nextPageStart(chunks, currentIndex: engine.currentIndex))
    }

    func previousPage() {
        engine.skip(toIndex: PageNavigator.previousPageStart(chunks, currentIndex: engine.currentIndex))
    }

    func setRate(_ value: Float) {
        engine.setRate(value)
    }

    func voiceOptions() -> [VoiceOption] {
        VoiceOptions.build(engine.voices(), languageTag: Locale.current.identifier)
    }

    func setVoice(_ identifier: String) {
        engine.setVoice(identifier)
    }

    func startSleepTimer(minutes: Int) {
        sleepTimer.start(minutes: minutes) { [weak self] in
            self?.engine.pause()
            self?.savePosition()
        }
    }

    func cancelSleepTimer() {
        sleepTimer.cancel()
    }

    func savePosition() {
        // Never save before the saved position was restored or under another file.
        guard let fileName = currentFileName, !chunks.isEmpty, pendingRestore == nil else { return }
        let index = min(max(engine.currentIndex, 0), chunks.count - 1)
        let entry = LibraryEntry(
            fileName: fileName,
            name: title,
            chunkIndex: index,
            charOffset: engine.currentOffset(),
            page: chunks[index].page,
            totalPages: totalPages,
            lastOpened: Date().timeIntervalSince1970
        )
        library = store.upsert(entry)
        lastSavedAt = Date()
    }

    private func engineChanged() {
        if engine.currentIndex != lastObservedIndex {
            lastObservedIndex = engine.currentIndex
            if Date().timeIntervalSince(lastSavedAt) >= 3 {
                savePosition()
            }
        }
        if !engine.playing && !chunks.isEmpty {
            savePosition()
        }
        updateNowPlaying()
    }

    private func load(fileName: String, displayName: String) {
        // The same document is already loaded: keep it playing.
        if currentFileName == fileName && !loading && !chunks.isEmpty { return }
        extractionTask?.cancel()
        loadID += 1
        let id = loadID
        pendingRestore = library.first { $0.fileName == fileName }
        title = displayName
        totalPages = 0
        loadedPages = 0
        loading = true
        errorMessage = nil
        chunks = []
        started = false
        engine.load([])
        engine.setLoading(true)
        currentFileName = fileName
        updateNowPlaying()
        let url = files.url(forFileName: fileName)
        extractionTask = Task.detached { [weak self] in
            var chunkCount = 0
            let error = PdfTextExtractor.extractPages(
                url: url,
                onTotal: { total in
                    DispatchQueue.main.async { self?.handleTotal(total, id: id) }
                },
                onPage: { page in
                    let pageChunks = SentenceChunker.chunk(TextCleaner.clean(page.rawText), page: page.number, startIndex: chunkCount)
                    chunkCount += pageChunks.count
                    DispatchQueue.main.async { self?.handlePage(page.number, chunks: pageChunks, id: id) }
                }
            )
            DispatchQueue.main.async { self?.handleFinished(error, id: id) }
        }
    }

    private func updateNowPlaying() {
        nowPlaying?.update(title: title, page: currentPage, totalPages: totalPages, playing: engine.playing)
    }

    private func handleTotal(_ total: Int, id: Int) {
        if id != loadID { return }
        totalPages = total
        updateNowPlaying()
    }

    private func handlePage(_ number: Int, chunks pageChunks: [Chunk], id: Int) {
        if id != loadID { return }
        loadedPages = number
        chunks += pageChunks
        engine.append(pageChunks)
        if let saved = pendingRestore {
            if chunks.count > saved.chunkIndex {
                engine.restore(index: saved.chunkIndex, offset: saved.charOffset)
                pendingRestore = nil
                started = true
                engine.play()
            }
        } else if !started && !pageChunks.isEmpty {
            started = true
            engine.play(fromIndex: 0)
        }
    }

    private func handleFinished(_ error: Error?, id: Int) {
        if id != loadID { return }
        loading = false
        engine.setLoading(false)
        if pendingRestore != nil {
            // The saved position is beyond the text, so start from the beginning.
            pendingRestore = nil
            if !chunks.isEmpty && !started {
                started = true
                engine.play(fromIndex: 0)
            }
        }
        if let error = error {
            errorMessage = error.localizedDescription
        } else if chunks.isEmpty {
            errorMessage = "No readable text found. Scanned PDFs are not supported yet."
        }
    }
}
