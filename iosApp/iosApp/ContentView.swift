import SwiftUI

struct ContentView: View {
    @State private var selectedTab: LiblyTab = .library
    @State private var darkMode = false

    var body: some View {
        NavigationStack {
            VStack(spacing: 16) {
                Picker("Tab", selection: $selectedTab) {
                    Text("Library").tag(LiblyTab.library)
                    Text("Settings").tag(LiblyTab.settings)
                }
                .pickerStyle(.segmented)

                switch selectedTab {
                case .library:
                    LibraryView()
                case .settings:
                    SettingsView(darkMode: $darkMode)
                }
            }
            .padding()
            .navigationTitle("Libly")
            .background(darkMode ? LiblyColors.darkBackground : LiblyColors.lightBackground)
        }
        .preferredColorScheme(darkMode ? .dark : .light)
    }
}

enum LiblyTab {
    case library
    case settings
}
