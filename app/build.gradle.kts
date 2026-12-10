import com.android.build.api.dsl.ApplicationExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

configure<ApplicationExtension> {
    namespace = "org.strawberryfoundations.reply"
    compileSdk = 37

    defaultConfig {
        applicationId = "org.strawberryfoundations.reply"
        minSdk = 33
        targetSdk = 37
        versionCode = 1_300_001
        versionName = "3.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    lint {
        baseline = file("lint-baseline.xml")
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.compose.foundation)
    val composeBom = platform(libs.androidx.compose.bom)

    // Compose
    implementation(composeBom)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // Material icons & Navigation
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    // Browser
    implementation(libs.androidx.browser)

    // Ktor
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)

    // Coil
    implementation(libs.coil.compose)

    // Accompanist
    implementation(libs.accompanist.flowlayout)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.ui.test.junit4)

    // Debug & Preview Tooling
    debugImplementation(libs.androidx.ui.tooling)
<<<<<<< HEAD
    debugImplementation(libs.androidx.ui.test.manifest)
=======
    implementation(libs.androidx.ui.test.manifest)

    ksp(libs.androidx.room.compiler)
>>>>>>> refs/remotes/origin/main
}