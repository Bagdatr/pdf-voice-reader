import SwiftUI
import UniformTypeIdentifiers

struct LibraryView: View {
    @ObservedObject var model: ReaderViewModel
    @Binding var showPlayer: Bool
    @State private var showingImporter = false

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("PDF Voice Reader")
                .font(.largeTitle)
            Button("Choose PDF") {
                showingImporter = true
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            nowPlayingCard
            Text("Recent files")
                .font(.title2)
            recentFiles
            Spacer()
        }
        .padding()
        .navigationTitle("")
        .fileImporter(isPresented: $showingImporter, allowedContentTypes: [.pdf], allowsMultipleSelection: false) { result in
            if case .success(let urls) = result, let url = urls.first {
                model.openExternal(url: url)
                showPlayer = true
            }
        }
    }

    @ViewBuilder
    private var nowPlayingCard: some View {
        if !model.chunks.isEmpty {
            Button {
                showPlayer = true
            } label: {
                VStack(alignment: .leading) {
                    Text("Now playing").font(.headline)
                    Text(model.title).lineLimit(1)
                    Text("Page \(model.currentPage) of \(model.totalPages)").font(.caption)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding()
                .background(.thinMaterial)
                .cornerRadius(10)
            }
            .buttonStyle(.plain)
        }
    }

    @ViewBuilder
    private var recentFiles: some View {
        if model.library.isEmpty {
            Text("No files yet. Tap Choose PDF.")
        } else {
            List(model.library, id: \.fileName) { entry in
                Button {
                    model.openEntry(entry)
                    showPlayer = true
                } label: {
                    entryRow(entry)
                }
            }
        }
    }

    private func entryRow(_ entry: LibraryEntry) -> some View {
        let progress = entry.totalPages > 0 ? Double(entry.page) / Double(entry.totalPages) : 0
        return VStack(alignment: .leading) {
            Text(entry.name).lineLimit(2)
            Text("Page \(entry.page) of \(entry.totalPages)").font(.caption)
            ProgressView(value: progress)
        }
        .frame(minHeight: 72, alignment: .leading)
    }
}
