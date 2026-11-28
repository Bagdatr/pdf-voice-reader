import AVFoundation
import Foundation

final class AudioSessionObserver {
    private let engine: SpeechEngine
    private var resumeAfterInterruption = false
    private var observers = [NSObjectProtocol]()

    init(engine: SpeechEngine) {
        self.engine = engine
        let center = NotificationCenter.default
        observers.append(center.addObserver(forName: AVAudioSession.interruptionNotification, object: nil, queue: nil) { [weak self] notification in
            DispatchQueue.main.async {
                self?.handleInterruption(notification)
            }
        })
        observers.append(center.addObserver(forName: AVAudioSession.routeChangeNotification, object: nil, queue: nil) { [weak self] notification in
            DispatchQueue.main.async {
                self?.handleRouteChange(notification)
            }
        })
    }

    deinit {
        let center = NotificationCenter.default
        observers.forEach { center.removeObserver($0) }
    }

    private func handleInterruption(_ notification: Notification) {
        guard let rawType = notification.userInfo?[AVAudioSessionInterruptionTypeKey] as? UInt,
              let type = AVAudioSession.InterruptionType(rawValue: rawType) else { return }
        if type == .began {
            resumeAfterInterruption = engine.playing
            if engine.playing {
                engine.pause()
            }
        } else if type == .ended {
            let rawOptions = notification.userInfo?[AVAudioSessionInterruptionOptionKey] as? UInt ?? 0
            let options = AVAudioSession.InterruptionOptions(rawValue: rawOptions)
            if resumeAfterInterruption && options.contains(.shouldResume) {
                engine.play()
            }
            resumeAfterInterruption = false
        }
    }

    private func handleRouteChange(_ notification: Notification) {
        guard let rawReason = notification.userInfo?[AVAudioSessionRouteChangeReasonKey] as? UInt,
              let reason = AVAudioSession.RouteChangeReason(rawValue: rawReason),
              reason == .oldDeviceUnavailable,
              engine.playing else { return }
        engine.pause()
    }
}
