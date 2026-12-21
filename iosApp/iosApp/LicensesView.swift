import SwiftUI
import SharedLogic

/// The third-party libraries in this build, each with its licence, which those licences ask the
/// app to pass on. The Gradle build that Xcode runs generates the list into the SharedLogic
/// framework, as AboutLibraries' JSON (see sharedLogic/build.gradle.kts), and this view decodes it.
struct LicensesView: View {
    var body: some View {
        Group {
            switch ThirdPartyList.decoded {
            case .success(let list):
                List(list.libraries) { library in
                    NavigationLink {
                        LibraryView(library: library, licenses: library.licenses.compactMap { list.licenses[$0] })
                    } label: {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(library.name)
                            Text(library.licenses.compactMap { list.licenses[$0]?.name }.joined(separator: ", "))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
            case .failure(let failure):
                ContentUnavailableView(
                    "The list couldn't be read",
                    systemImage: "exclamationmark.triangle",
                    description: Text(failure.message)
                )
            }
        }
        .navigationTitle("Open-source licenses")
    }
}

private struct LibraryView: View {
    let library: AboutLibrariesExport.Library
    let licenses: [AboutLibrariesExport.License]

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text([library.uniqueId, library.artifactVersion].compactMap { $0 }.joined(separator: " "))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                if let website = library.website, let url = URL(string: website) {
                    Link(website, destination: url)
                        .font(.footnote)
                }
                ForEach(Array(licenses.enumerated()), id: \.offset) { _, license in
                    Text(license.name)
                        .font(.headline)
                    Text(license.content ?? "")
                        .font(.footnote)
                        .textSelection(.enabled)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding()
        }
        .navigationTitle(library.name)
        .navigationBarTitleDisplayMode(.inline)
    }
}

/// The generated list, decoded once, when the view first needs it.
private enum ThirdPartyList {
    struct Failure: Error {
        let message: String
    }

    @MainActor static let decoded: Result<AboutLibrariesExport, Failure> = {
        do {
            let json = Data(IosComposition.shared.thirdPartyLicenses.utf8)
            var list = try JSONDecoder().decode(AboutLibrariesExport.self, from: json)
            list.libraries.sort { $0.name.localizedCaseInsensitiveCompare($1.name) == .orderedAscending }
            return .success(list)
        } catch {
            return .failure(Failure(message: String(describing: error)))
        }
    }()
}

/// AboutLibraries' JSON, as far as the views need it.
private struct AboutLibrariesExport: Decodable {
    var libraries: [Library]
    /// By the keys that `Library.licenses` lists.
    let licenses: [String: License]

    struct Library: Decodable, Identifiable {
        let uniqueId: String
        let artifactVersion: String?
        let name: String
        let website: String?
        let licenses: [String]

        var id: String { uniqueId }
    }

    struct License: Decodable {
        let name: String
        let content: String?
    }
}

#Preview {
    NavigationStack {
        LicensesView()
    }
}
