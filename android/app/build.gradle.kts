plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val qrcraftBrandResDir = layout.buildDirectory.dir("generated/qrcraftBrandRes")
val prepareQrcraftBrandAssets by tasks.registering(Copy::class) {
    from(rootProject.file("../Assets/QRCRAFT-BrandLogo.png")) {
        rename { "qrcraft_brand_logo.png" }
    }
    from(rootProject.file("../Assets/QRCRAFT-BrandLogo.png")) {
        rename { "qrcraft_qr_logo.png" }
    }
    from(rootProject.file("../Assets/QRCraft-AppIcon.png")) {
        rename { "qrcraft_app_icon.png" }
    }
    from(rootProject.file("../Assets/QRCRAFT-STARTINGSCREEN.png")) {
        rename { "qrcraft_starting_screen.png" }
    }
    into(qrcraftBrandResDir.map { it.dir("drawable-nodpi") })
}

android {
    namespace = "com.friedbrain.qrcraft"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.friedbrain.qrcraft"
        minSdk = 24
        targetSdk = 35
        versionCode = 7
        versionName = "0.7.0"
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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    sourceSets.getByName("main").res.srcDir(qrcraftBrandResDir)
}

tasks.named("preBuild").configure { dependsOn(prepareQrcraftBrandAssets) }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
