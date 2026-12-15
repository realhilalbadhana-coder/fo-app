plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.android.compose.screenshot")
}

android {
    namespace = "com.hilal.fochat"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.hilal.fochat"
        minSdk = 24
        targetSdk = 34
        versionCode = 116
        versionName = "0.0.0.17"
        buildConfigField("String", "API_BASE_URL", "\"https://fo-chat-proxy.onrender.com\"")
    }

    signingConfigs {
        create("shared") {
            storeFile = file("../keystore/fochat.jks")
            storePassword = "fochat"
            keyAlias = "fochat"
            keyPassword = "fochat"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("shared")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    experimentalProperties["android.experimental.enableScreenshotTest"] = true

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    screenshotTestImplementation(platform("androidx.compose:compose-bom:2024.06.00"))
    screenshotTestImplementation("androidx.compose.ui:ui-tooling")
    screenshotTestImplementation("androidx.compose.material3:material3")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
}
