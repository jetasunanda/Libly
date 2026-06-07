import SwiftUI

struct ImportRiskDecisionView: View {
    let summary: String
    let findings: [String]
    let onCancel: () -> Void
    let onSaveQuarantine: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("File berisiko")
                .font(.title2.bold())
            Text(summary)
            ForEach(findings, id: \.self) { finding in
                Text(finding)
            }
            HStack {
                Button("Batal", action: onCancel)
                Button("Simpan karantina", action: onSaveQuarantine)
                    .buttonStyle(.borderedProminent)
            }
        }
        .padding()
    }
}
