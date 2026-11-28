import SwiftUI

struct ContentView: View {
    @ObservedObject var model: ReaderViewModel
    @State private var showPlayer = false
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        NavigationStack {
            LibraryView(model: model, showPlayer: $showPlayer)
                .navigationDestination(isPresented: $showPlayer) {
                    PlayerView(model: model)
                }
        }
        .onOpenURL { url in
            model.openExternal(url: url)
            showPlayer = true
        }
        .onChange(of: scenePhase) { phase in
            if phase != .active {
                model.savePosition()
            }
        }
    }
}
