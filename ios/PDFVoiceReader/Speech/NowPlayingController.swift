import Foundation
import MediaPlayer

final class NowPlayingController {
    private let engine: SpeechEngine
    private var targets = [Any]()

    init(engine: SpeechEngine, onNextPage: @escaping () -> Void, onPreviousPage: @escaping () -> Void) {
        self.engine = engine
        let commands = MPRemoteCommandCenter.shared()
        targets.append(commands.playCommand.addTarget { [weak self] _ in
            DispatchQueue.main.async {
                if let self = self, !self.engine.playing {
                    self.engine.play()
                }
            }
            return .success
        })
        targets.append(commands.pauseCommand.addTarget { [weak self] _ in
            DispatchQueue.main.async {
                self?.engine.pause()
            }
            return .success
        })
        targets.append(commands.togglePlayPauseCommand.addTarget { [weak self] _ in
            DispatchQueue.main.async {
                guard let self = self else { return }
                if self.engine.playing {
                    self.engine.pause()
                } else {
                    self.engine.play()
                }
            }
            return .success
        })
        targets.append(commands.nextTrackCommand.addTarget { _ in
            DispatchQueue.main.async {
                onNextPage()
            }
            return .success
        })
        targets.append(commands.previousTrackCommand.addTarget { _ in
            DispatchQueue.main.async {
                onPreviousPage()
            }
            return .success
        })
    }

    deinit {
        let commands = MPRemoteCommandCenter.shared()
        targets.forEach { target in
            commands.playCommand.removeTarget(target)
            commands.pauseCommand.removeTarget(target)
            commands.togglePlayPauseCommand.removeTarget(target)
            commands.nextTrackCommand.removeTarget(target)
            commands.previousTrackCommand.removeTarget(target)
        }
    }

    func update(title: String, page: Int, totalPages: Int, playing: Bool) {
        guard totalPages > 0 else {
            MPNowPlayingInfoCenter.default().nowPlayingInfo = nil
            return
        }
        MPNowPlayingInfoCenter.default().nowPlayingInfo = [
            MPMediaItemPropertyTitle: title.isEmpty ? "PDF Voice Reader" : title,
            MPMediaItemPropertyArtist: "Page \(page) of \(totalPages)",
            MPNowPlayingInfoPropertyPlaybackRate: playing ? 1.0 : 0.0
        ]
    }
}
