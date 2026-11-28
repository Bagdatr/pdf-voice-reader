import SwiftUI

@main
struct PDFVoiceReaderApp: App {
    @StateObject private var model = ReaderViewModel()
    var body: some Scene {
        WindowGroup {
            ContentView(model: model)
        }
    }
}
