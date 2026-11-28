import Combine
import Foundation

// All state is changed on the main thread only; background work hops back with DispatchQueue.main.
final class ReaderViewModel: ObservableObject {
    let engine = SpeechEngine()
    @Published var title = ""
    @Published var totalPages = 0
    @Published var loadedPages = 0
    @Published var loading = false
    @Published var errorMessage: String?
    @Published var chunks = [Chunk]()

    private let audioSessionObserver: AudioSessionObserver
    let sleepTimer = SleepTimer()
    private var nowPlaying: NowPlayingController!
    private var extractionTask: Task<Void, Never>?
    private var loadID = 0
    private var started = false
    private var cancellables = Set<AnyCancellable>()

    init() {
        audioSessionObserver = AudioSessionObserver(engine: engine)
        engine.objectWillChange
            .sink { [weak self] _ in
                self?.objectWillChange.send()
                DispatchQueue.main.async { self?.updateNowPlaying() }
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

    func open(url: URL) {
        extractionTask?.cancel()
        loadID += 1
        let id = loadID
        title = url.deletingPathExtension().lastPathComponent
        totalPages = 0
        loadedPages = 0
        loading = true
        errorMessage = nil
        chunks = []
        started = false
        engine.load([])
        engine.setLoading(true)
        updateNowPlaying()
        let accessed = url.startAccessingSecurityScopedResource()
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
            if accessed { url.stopAccessingSecurityScopedResource() }
            DispatchQueue.main.async { self?.handleFinished(error, id: id) }
        }
    }

    func togglePlay() {
        if engine.playing {
            engine.pause()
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
        }
    }

    func cancelSleepTimer() {
        sleepTimer.cancel()
    }

    var sleepTimerText: String? {
        guard let seconds = sleepTimer.remainingSeconds else { return nil }
        return SleepTimerLabel.remaining(Int64(seconds) * 1000)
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
        if !started && !pageChunks.isEmpty {
            started = true
            engine.play(fromIndex: 0)
        }
    }

    private func handleFinished(_ error: Error?, id: Int) {
        if id != loadID { return }
        loading = false
        engine.setLoading(false)
        if let error = error {
            errorMessage = error.localizedDescription
        } else if chunks.isEmpty {
            errorMessage = "No readable text found. Scanned PDFs are not supported yet."
        }
    }
}
