import SwiftUI
import SharedLogic

/// Lays out what the shared `PassportPresenter` says; the texts come from Kotlin, so both apps
/// say the same.
struct ContentView: View {
    let presenter: PassportPresenter

    @State private var howItGotHere: PassportSection?
    @State private var pipeline: PassportSection?

    var body: some View {
        NavigationStack {
            List {
                PassportSectionView(section: presenter.thisBuild())
                if let howItGotHere {
                    PassportSectionView(section: howItGotHere)
                }
                if let pipeline {
                    PassportSectionView(section: pipeline)
                } else {
                    Section("Live pipeline") {
                        ProgressView()
                    }
                }
                Section {
                    NavigationLink("Open-source licenses") {
                        LicensesView()
                    }
                }
            }
            .navigationTitle("SeeMyCICD")
            .refreshable {
                await loadPipeline()
            }
            .task {
                howItGotHere = try? await presenter.howItGotHere()
                await loadPipeline()
            }
        }
    }

    private func loadPipeline() async {
        if let section = try? await presenter.livePipeline() {
            pipeline = section
        }
    }
}

private struct PassportSectionView: View {
    let section: PassportSection

    var body: some View {
        Section {
            ForEach(Array(section.rows.enumerated()), id: \.offset) { _, row in
                PassportRowView(row: row)
            }
        } header: {
            Text(section.title)
        } footer: {
            if let note = section.note {
                Text(note)
            }
        }
    }
}

private struct PassportRowView: View {
    let row: PassportRow

    var body: some View {
        Group {
            if let link = row.link, let url = URL(string: link) {
                Link(destination: url) {
                    content(valueColor: .accentColor)
                }
            } else {
                content(valueColor: .primary)
            }
        }
        .listRowBackground(row.highlighted ? Color.accentColor.opacity(0.15) : nil)
    }

    private func content(valueColor: Color) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack(alignment: .firstTextBaseline) {
                Text(row.label)
                    .foregroundStyle(.secondary)
                    .fontWeight(row.highlighted ? .semibold : nil)
                Spacer()
                Text(row.value)
                    .foregroundStyle(valueColor)
                    .multilineTextAlignment(.trailing)
            }
            if let detail = row.detail {
                Text(detail)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
    }
}

#Preview {
    ContentView(presenter: IosComposition.shared.presenter(probe: AppTransactionProbe()))
}
