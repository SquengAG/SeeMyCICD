import SwiftUI
import SharedLogic

@main
struct iOSApp: App {
    private let presenter = IosComposition.shared.presenter(probe: AppTransactionProbe())

    var body: some Scene {
        WindowGroup {
            ContentView(presenter: presenter)
        }
    }
}
