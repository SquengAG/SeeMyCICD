import SharedLogic
import StoreKit

/// The Swift half of the install-source adapter. StoreKit 2's `AppTransaction`, which tells
/// TestFlight from the App Store, has no Objective-C API, so the Kotlin half
/// (`IosInstallSourceLookup`) can't call it and asks this probe instead.
///
/// Main-actor isolated, like the rest of the app: Kotlin/Native calls the probe on the main
/// thread, because Swift calls the shared code's suspend functions there. The conformance is
/// `@preconcurrency` because the Kotlin protocol says nothing about isolation. Swift checks at
/// run time that it is called on the main thread.
@MainActor
final class AppTransactionProbe: @preconcurrency StoreEnvironmentProbe {
    func probe(completion: @escaping (InstallChannel) -> Void) {
        Task {
            completion(await Self.channel())
        }
    }

    private static func channel() async -> InstallChannel {
        guard let result = try? await AppTransaction.shared else {
            #if targetEnvironment(simulator)
            // Launched outside Xcode, e.g. with simctl: still a development machine's build.
            return .localDevelopment
            #else
            return .unknown
            #endif
        }
        let transaction: AppTransaction
        switch result {
        case .verified(let verified):
            transaction = verified
        case .unverified(let unverified, _):
            transaction = unverified
        }
        switch transaction.environment {
        case .xcode:
            return .localDevelopment
        case .sandbox:
            return .testflight
        case .production:
            return .appStore
        default:
            return .unknown
        }
    }
}
