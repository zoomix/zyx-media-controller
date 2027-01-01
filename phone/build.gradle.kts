plugins {
    id("com.android.application")
    kotlin("plugin.compose")
}

android {
    namespace = "se.kvrgic.mediawristremote.phone"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "se.kvrgic.mediawristremote"
        minSdk = 26
        targetSdk = 36
        // Phone and watch share the application id, so their version codes must never collide.
        versionCode = 1001
        versionName = "1.0.1"
    }

    signingConfigs {
        // The key and its passwords stay out of the repository, in ~/.gradle/gradle.properties.
        val storePath = providers.gradleProperty("wristremote.storeFile").orNull
        if (storePath != null) {
            create("upload") {
                storeFile = file(storePath)
                storePassword = providers.gradleProperty("wristremote.storePassword").get()
                keyAlias = providers.gradleProperty("wristremote.keyAlias").get()
                keyPassword = providers.gradleProperty("wristremote.keyPassword").get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.media:media:1.8.0")
    implementation("androidx.wear:wear-remote-interactions:1.2.0")
    implementation("com.google.android.gms:play-services-wearable:20.0.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
