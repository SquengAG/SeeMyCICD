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
    func probe(completion: @escaping (InstallChannel, String?) -> Void) {
        Task {
            let (channel, detail) = await Self.channel()
            completion(channel, detail)
        }
    }

    /// The channel, and why StoreKit couldn't tell if it's `.unknown`.
    private static func channel() async -> (InstallChannel, String?) {
        let result: VerificationResult<AppTransaction>
        do {
            result = try await AppTransaction.shared
        } catch {
            #if targetEnvironment(simulator)
            // Launched outside Xcode, e.g. with simctl: still a development machine's build.
            return (.localDevelopment, nil)
            #else
            return (.unknown, "StoreKit: " + describe(error))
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
            return (.localDevelopment, nil)
        case .sandbox:
            return (.testflight, nil)
        case .production:
            return (.appStore, nil)
        default:
            return (.unknown, "StoreKit: environment " + transaction.environment.rawValue)
        }
    }

    /// StoreKit wraps what went wrong in a `StoreKitError`, which may carry the error underneath.
    /// For the first TestFlight build, on 15 December 2026, the device's log showed
    /// `SKInternalErrorDomain` 13, and the app only said "Unknown".
    private static func describe(_ error: any Error) -> String {
        if let storeKitError = error as? StoreKitError {
            switch storeKitError {
            case .systemError(let underlying):
                return describe(underlying)
            case .networkError(let urlError):
                return "network error \(urlError.code.rawValue)"
            default:
                if let underlying = (storeKitError as NSError).userInfo[NSUnderlyingErrorKey] as? NSError {
                    return "\(storeKitError), \(underlying.domain) \(underlying.code)"
                }
                return "\(storeKitError)"
            }
        }
        let nsError = error as NSError
        return "\(nsError.domain) \(nsError.code)"
    }
}
