import AVFoundation
import Foundation

final class SpeechEngine: NSObject, ObservableObject, AVSpeechSynthesizerDelegate {
    @Published private(set) var ready = true
    @Published private(set) var currentIndex = 0
    @Published private(set) var playing = false
    @Published private(set) var ended = false
    @Published private(set) var rate = SpeedRange.defaultValue
    @Published private(set) var voiceIdentifier: String?

    private let synthesizer = AVSpeechSynthesizer()
    private var chunks = [Chunk]()
    private var loading = false
    private var waiting = false
    private var resumeOffset = 0
    private var spokenBase = 0
    private var latestWordOffset = 0
    private var currentUtterance: AVSpeechUtterance?

    override init() {
        super.init()
        synthesizer.delegate = self
    }

    func load(_ newChunks: [Chunk]) {
        stopSpeech()
        chunks = newChunks
        currentIndex = 0
        ended = false
        waiting = false
        resumeOffset = 0
        latestWordOffset = 0
    }

    func append(_ newChunks: [Chunk]) {
        if newChunks.isEmpty { return }
        let nextIndex = chunks.count
        chunks += newChunks
        if waiting {
            waiting = false
            speak(index: nextIndex, offset: 0)
        }
    }

    func setLoading(_ value: Bool) {
        loading = value
        // Loading ended while waiting for more text means the document is finished.
        if !value && waiting {
            waiting = false
            playing = false
            ended = true
        }
    }

    func play(fromIndex: Int? = nil) {
        if chunks.isEmpty { return }
        let index = ended ? 0 : clampIndex(fromIndex ?? currentIndex)
        let offset = (!ended && index == currentIndex) ? resumeOffset : 0
        speak(index: index, offset: offset)
    }

    func pause() {
        resumeOffset = waiting ? 0 : currentOffset()
        waiting = false
        stopSpeech()
    }

    func restore(index: Int, offset: Int) {
        if chunks.isEmpty { return }
        stopSpeech()
        currentIndex = clampIndex(index)
        ended = false
        playing = false
        resumeOffset = offset
        latestWordOffset = offset
    }

    func skip(toIndex index: Int) {
        if chunks.isEmpty { return }
        speak(index: clampIndex(index), offset: 0)
    }

    func setRate(_ multiplier: Float) {
        rate = SpeedRange.clamp(multiplier)
        restartIfPlaying()
    }

    func voices() -> [VoiceInfo] {
        AVSpeechSynthesisVoice.speechVoices().map { voice in
            let quality = voice.quality == .premium ? 3 : (voice.quality == .enhanced ? 2 : 1)
            return VoiceInfo(identifier: voice.identifier, name: voice.name, languageTag: voice.language, quality: quality)
        }
    }

    func setVoice(_ identifier: String) {
        voiceIdentifier = identifier
        restartIfPlaying()
    }

    func currentOffset() -> Int {
        playing ? latestWordOffset : resumeOffset
    }

    private func clampIndex(_ index: Int) -> Int {
        min(max(index, 0), chunks.count - 1)
    }

    private func restartIfPlaying() {
        if !playing || waiting { return }
        speak(index: currentIndex, offset: latestWordOffset)
    }

    private func stopSpeech() {
        currentUtterance = nil
        synthesizer.stopSpeaking(at: .immediate)
        playing = false
    }

    private func chosenVoice() -> AVSpeechSynthesisVoice? {
        if let identifier = voiceIdentifier, let voice = AVSpeechSynthesisVoice(identifier: identifier) {
            return voice
        }
        return AVSpeechSynthesisVoice(language: AVSpeechSynthesisVoice.currentLanguageCode())
    }

    private func activateAudioSession() {
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(.playback, mode: .spokenAudio)
        try? session.setActive(true)
    }

    private func speak(index: Int, offset: Int) {
        if !chunks.indices.contains(index) { return }
        currentUtterance = nil
        synthesizer.stopSpeaking(at: .immediate)
        waiting = false
        currentIndex = index
        ended = false
        playing = true
        let text = chunks[index].text as NSString
        let safeOffset = min(max(offset, 0), text.length)
        spokenBase = safeOffset
        latestWordOffset = safeOffset
        resumeOffset = safeOffset
        if safeOffset >= text.length {
            finishCurrent()
            return
        }
        let utterance = AVSpeechUtterance(string: text.substring(from: safeOffset))
        utterance.rate = SpeechRate.utteranceRate(forMultiplier: rate)
        utterance.voice = chosenVoice()
        currentUtterance = utterance
        activateAudioSession()
        synthesizer.speak(utterance)
    }

    private func finishCurrent() {
        resumeOffset = 0
        if currentIndex + 1 < chunks.count {
            speak(index: currentIndex + 1, offset: 0)
        } else if loading {
            waiting = true
        } else {
            playing = false
            ended = true
        }
    }

    func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, willSpeakRangeOfSpeechString characterRange: NSRange, utterance: AVSpeechUtterance) {
        let location = characterRange.location
        DispatchQueue.main.async {
            if utterance === self.currentUtterance {
                self.latestWordOffset = self.spokenBase + location
            }
        }
    }

    func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, didFinish utterance: AVSpeechUtterance) {
        DispatchQueue.main.async {
            if utterance === self.currentUtterance {
                self.finishCurrent()
            }
        }
    }
}
