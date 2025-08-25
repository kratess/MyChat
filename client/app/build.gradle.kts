plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "dev.kratess.mychat"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.kratess.mychat"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
        viewBinding = true
    }
}

dependencies {
    implementation(libs.glide)
    annotationProcessor(libs.compiler)
    implementation(libs.flexbox)
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    implementation(libs.gson)

    implementation(libs.lifecycle.process)      // For ProcessLifecycleOwner
    implementation(libs.lifecycle.runtime)      // For lifecycle runtime
    // Also include lifecycle common if needed:
    implementation(libs.lifecycle.common.java8)

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    implementation(libs.lifecycle.livedata.ktx)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}