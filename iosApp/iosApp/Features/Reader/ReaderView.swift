import SwiftUI

struct ReaderView: View {
    let book: LibraryBook
    @State private var progress = 0.0
    @State private var selectedText = ""
    @State private var note = ""

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            if book.isQuarantined {
                Text("File berada di karantina")
                    .font(.title2.bold())
                    .foregroundStyle(.red)
                Text(book.riskSummary)
                Text("File tidak dibuka otomatis.")
            } else {
                Text("Reader \(book.format)")
                    .font(.title2.bold())
                Text("Lokasi baca terakhir: \(Int(progress * 100))%")
                Button("Lanjut") {
                    progress = min(1.0, progress + 0.05)
                }
                TextField("Kalimat yang ditandai", text: $selectedText)
                    .textFieldStyle(.roundedBorder)
                TextField("Catatan", text: $note)
                    .textFieldStyle(.roundedBorder)
                Button("Simpan Highlight") {
                    selectedText = ""
                    note = ""
                }
                .disabled(selectedText.isEmpty)
            }
            Spacer()
        }
        .padding()
        .navigationTitle(book.title)
    }
}
