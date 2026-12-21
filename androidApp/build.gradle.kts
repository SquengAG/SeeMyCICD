import com.mikepenz.aboutlibraries.plugin.StrictMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.aboutLibrariesAndroid)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

// The third-party libraries in the app and their licences, which the app lists under
// "Open-source licenses". AboutLibraries' Android plugin collects them from each variant's
// runtime classpath into the resource raw/aboutlibraries.json. sharedLogic does the same for the
// iOS framework; keep the two configurations alike.
aboutLibraries {
    // No network: the licence texts come from the repository, and a build doesn't spend GitHub
    // API requests.
    offlineMode = true
    collect {
        configPath = layout.settingsDirectory.dir("aboutlibraries")
        // BOMs only align versions; they ship no code.
        includePlatform = false
    }
    // A library under any other licence fails the build, so a new one is looked at before it
    // ships. MIT asks for the holder's copyright notice, which the plugin doesn't record, so
    // aboutlibraries/licenses/MIT.json carries slf4j's, and MIT is allowed for slf4j only.
    license {
        strictMode = StrictMode.FAIL
        allowedLicenses.add("Apache-2.0")
        allowedLicensesMap = mapOf("MIT" to listOf("org.slf4j"))
    }
}

// A release's version and build number. release.yml passes the tag without its "v", and its own
// run number, which iOS gets as well. Other builds keep the defaults in defaultConfig, the same
// as iosApp/Configuration/Config.xcconfig's.
val releaseVersionName = providers.gradleProperty("seemycicd.versionName")
val releaseBuildNumber = providers.gradleProperty("seemycicd.buildNumber").map {
    it.toIntOrNull()?.takeIf { number -> number > 0 }
        ?: error("seemycicd.buildNumber must be a positive whole number, not \"$it\"")
}

// The upload key exists only in release.yml's job, in the `testing` environment, which decodes it
// into the runner's temporary directory. Without it, bundleRelease produces an unsigned bundle,
// which Play refuses, so nothing built elsewhere can be uploaded by mistake.
val uploadKeystore = providers.environmentVariable("ANDROID_UPLOAD_KEYSTORE_PATH")

dependencies {
    implementation(project(":sharedUI"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.material3)
    implementation(libs.aboutlibraries.composeM3)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "com.squeng.seemycicd"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.squeng.seemycicd"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = releaseBuildNumber.getOrElse(1)
        versionName = releaseVersionName.getOrElse("1.0")
    }
    signingConfigs {
        if (uploadKeystore.isPresent) {
            create("upload") {
                storeFile = file(uploadKeystore.get())
                storeType = "pkcs12"
                // PKCS12 has a single password, for the keystore and the key alike.
                storePassword = providers.environmentVariable("ANDROID_UPLOAD_KEYSTORE_PASSWORD").get()
                keyPassword = storePassword
                keyAlias = providers.environmentVariable("ANDROID_UPLOAD_KEY_ALIAS").get()
            }
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("upload")
            // R8 shrinks and obfuscates the release build. Its mapping file, which turns stack
            // traces back into readable ones, goes to Play with the bundle.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}
