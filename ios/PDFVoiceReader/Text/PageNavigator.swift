enum PageNavigator {
    static func firstIndexOfPage(_ chunks: [Chunk], page: Int) -> Int {
        if chunks.isEmpty { return 0 }
        return chunks.firstIndex { $0.page >= page } ?? chunks.count - 1
    }

    static func nextPageStart(_ chunks: [Chunk], currentIndex: Int) -> Int {
        if chunks.isEmpty { return 0 }
        let index = min(max(currentIndex, 0), chunks.count - 1)
        return chunks.firstIndex { $0.page > chunks[index].page } ?? chunks.count - 1
    }

    static func previousPageStart(_ chunks: [Chunk], currentIndex: Int) -> Int {
        if chunks.isEmpty { return 0 }
        let index = min(max(currentIndex, 0), chunks.count - 1)
        let page = chunks[index].page
        guard let firstCurrent = chunks.firstIndex(where: { $0.page == page }), firstCurrent > 0 else { return 0 }
        let previousPage = chunks[firstCurrent - 1].page
        return chunks.firstIndex { $0.page == previousPage } ?? 0
    }
}
