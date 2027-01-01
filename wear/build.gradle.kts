plugins {
    id("com.android.application")
    kotlin("plugin.compose")
}

android {
    namespace = "se.kvrgic.mediawristremote.wear"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "se.kvrgic.mediawristremote"
        minSdk = 30
        targetSdk = 36
        // Phone and watch share the application id, so their version codes must never collide.
        versionCode = 2000
        versionName = "1.0.0"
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
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.wear.compose:compose-foundation:1.7.2")
    implementation("androidx.wear.compose:compose-material3:1.7.2")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.media:media:1.8.0")
    implementation("com.google.android.gms:play-services-wearable:20.0.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
