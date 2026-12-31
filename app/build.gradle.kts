plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.n3p_tun3.sidekick"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.n3p_tun3.sidekick"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "1.1.0"
    }

    // Release signing comes from environment variables (set by CI from repository secrets).
    // Without them, release builds fall back to the debug key so anyone can build locally.
    val releaseKeystore: String? = System.getenv("SIDEKICK_KEYSTORE")
    signingConfigs {
        create("release") {
            if (releaseKeystore != null) {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("SIDEKICK_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("SIDEKICK_KEY_ALIAS")
                keyPassword = System.getenv("SIDEKICK_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName(if (releaseKeystore != null) "release" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    testImplementation("junit:junit:4.13.2")
}
