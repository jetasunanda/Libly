import SwiftUI

struct SettingsView: View {
    @Binding var darkMode: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Toggle("Dark mode", isOn: $darkMode)
            Text("Tema Charcoal & Soft Blue")
            Text("Online malware scan akan meminta consent sebelum upload file.")
            Text("Backup MVP diarahkan ke export/import file.")
            Spacer()
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
