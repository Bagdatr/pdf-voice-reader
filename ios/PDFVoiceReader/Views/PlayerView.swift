import SwiftUI
import UniformTypeIdentifiers

struct PlayerView: View {
    @ObservedObject var model: ReaderViewModel
    @State private var showingImporter = false

    var body: some View {
        VStack(spacing: 16) {
            header
            textArea
            openButton
            controls
            speedRow
            voiceMenu
            sleepTimerMenu
            errorText
        }
        .padding()
        .fileImporter(isPresented: $showingImporter, allowedContentTypes: [.pdf], allowsMultipleSelection: false) { result in
            if case .success(let urls) = result, let url = urls.first {
                model.open(url: url)
            }
        }
    }

    private var header: some View {
        VStack(spacing: 4) {
            Text(model.title.isEmpty ? "PDF Voice Reader" : model.title)
                .font(.title2)
                .lineLimit(1)
            if model.totalPages > 0 {
                Text("Page \(model.currentPage) of \(model.totalPages)")
            }
            if model.loading {
                ProgressView()
            }
        }
    }

    private var textArea: some View {
        ScrollView {
            Text(model.currentText.isEmpty ? "Open a PDF to start listening" : model.currentText)
                .font(.system(size: 26))
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding()
        }
    }

    private var openButton: some View {
        Button {
            showingImporter = true
        } label: {
            Label("Open PDF", systemImage: "doc")
                .frame(maxWidth: .infinity)
        }
        .buttonStyle(.borderedProminent)
        .controlSize(.large)
    }

    private var controls: some View {
        HStack(spacing: 32) {
            Button {
                model.previousPage()
            } label: {
                Image(systemName: "backward.fill").font(.system(size: 32))
            }
            .accessibilityLabel("Previous page")
            Button {
                model.togglePlay()
            } label: {
                Image(systemName: model.engine.playing ? "pause.fill" : "play.fill").font(.system(size: 56))
            }
            .accessibilityLabel(model.engine.playing ? "Pause" : "Play")
            Button {
                model.nextPage()
            } label: {
                Image(systemName: "forward.fill").font(.system(size: 32))
            }
            .accessibilityLabel("Next page")
        }
    }

    private var speedRow: some View {
        HStack {
            Text(String(format: "Speed %.1fx", model.engine.rate))
            Slider(
                value: Binding(get: { model.engine.rate }, set: { model.setRate($0) }),
                in: SpeedRange.min...SpeedRange.max,
                step: SpeedRange.step
            )
        }
    }

    private var voiceMenu: some View {
        Menu {
            ForEach(model.voiceOptions(), id: \.identifier) { option in
                Button(option.label) { model.setVoice(option.identifier) }
            }
        } label: {
            Label("Voice", systemImage: "speaker.wave.2")
        }
    }

    private var sleepTimerMenu: some View {
        Menu {
            ForEach(SleepTimerOptions.minutes, id: \.self) { minutes in
                Button("\(minutes) minutes") {
                    model.startSleepTimer(minutes: minutes)
                }
            }
            if model.sleepTimer.remainingSeconds != nil {
                Button("Off") {
                    model.cancelSleepTimer()
                }
            }
        } label: {
            Label(model.sleepTimerText ?? "Sleep timer", systemImage: "moon.zzz")
        }
    }

    @ViewBuilder
    private var errorText: some View {
        if let message = model.errorMessage {
            Text(message).foregroundColor(.red)
        }
    }
}
