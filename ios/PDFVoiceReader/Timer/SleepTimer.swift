import Combine
import Foundation

final class SleepTimer: ObservableObject {
    @Published private(set) var remainingSeconds: Int?
    private var timer: Timer?
    private var endsAt: Date?
    private var onExpired: (() -> Void)?

    func start(minutes: Int, onExpired: @escaping () -> Void) {
        cancel()
        endsAt = Date().addingTimeInterval(TimeInterval(minutes * 60))
        self.onExpired = onExpired
        updateRemaining()
        timer = Timer.scheduledTimer(withTimeInterval: 1, repeats: true) { [weak self] _ in
            self?.updateRemaining()
        }
    }

    func cancel() {
        timer?.invalidate()
        timer = nil
        endsAt = nil
        onExpired = nil
        remainingSeconds = nil
    }

    private func updateRemaining() {
        guard let endsAt = endsAt else { return }
        let seconds = max(0, Int(ceil(endsAt.timeIntervalSinceNow)))
        if seconds > 0 {
            remainingSeconds = seconds
            return
        }
        let expiration = onExpired
        timer?.invalidate()
        timer = nil
        endsAt = nil
        onExpired = nil
        remainingSeconds = nil
        expiration?()
    }
}
