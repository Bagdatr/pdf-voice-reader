import SwiftUI

struct ContentView: View {
    @StateObject private var model = ReaderViewModel()
    var body: some View { PlayerView(model: model) }
}
