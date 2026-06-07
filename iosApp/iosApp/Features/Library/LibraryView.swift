import SwiftUI

struct LibraryView: View {
    @State private var query = ""
    @State private var books: [LibraryBook] = []
    @State private var riskMessage: String?

    var body: some View {
        VStack(spacing: 12) {
            HStack {
                TextField("Cari ebook", text: $query)
                    .textFieldStyle(.roundedBorder)
                Button("Import") {
                    riskMessage = "Importer iOS disiapkan untuk PDFKit/Readium dan validasi shared KMP."
                }
            }

            if books.isEmpty {
                VStack(alignment: .leading, spacing: 8) {
                    Text("Library kosong")
                        .font(.headline)
                    Text("Import PDF atau EPUB untuk mulai membaca offline.")
                        .font(.subheadline)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding()
                .background(.thinMaterial)
                .clipShape(RoundedRectangle(cornerRadius: 20))
            } else {
                List(books) { book in
                    NavigationLink(book.title) {
                        ReaderView(book: book)
                    }
                }
            }
        }
        .alert("Info", isPresented: Binding(get: { riskMessage != nil }, set: { if !$0 { riskMessage = nil } })) {
            Button("OK") { riskMessage = nil }
        } message: {
            Text(riskMessage ?? "")
        }
    }
}

struct LibraryBook: Identifiable {
    let id: String
    let title: String
    let format: String
    let isQuarantined: Bool
    let riskSummary: String
}
