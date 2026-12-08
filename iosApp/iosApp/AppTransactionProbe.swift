import SharedLogic
import StoreKit

/// The Swift half of the install-source adapter. StoreKit 2's `AppTransaction`, which tells
/// TestFlight from the App Store, has no Objective-C API, so the Kotlin half
/// (`IosInstallSourceLookup`) can't call it and asks this probe instead.
final class AppTransactionProbe: StoreEnvironmentProbe {
    func probe(completion: @escaping (InstallChannel) -> Void) {
        Task { @MainActor in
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
