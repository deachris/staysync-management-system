import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val mapsApiKey: String = Properties().let { props ->
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { props.load(it) }
    props.getProperty("MAPS_API_KEY", "")
}

val aiApiKey: String = Properties().let { props ->
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { props.load(it) }
    props.getProperty("AI_API_KEY", "")
}

android {
    namespace = "com.example.staysync"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.staysync"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        manifestPlaceholders["AI_API_KEY"] = aiApiKey
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)

    // Database lokal
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")

    // Tampilkan foto
    implementation("com.github.bumptech.glide:glide:4.16.0")
    implementation("androidx.viewpager2:viewpager2:1.1.0")

    // Media3 ExoPlayer
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")

    // GPS dan Maps (dipakai di tahap berikutnya)
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("com.google.android.gms:play-services-maps:18.2.0")

    // Fitur AI (Tahap C): ringkasan review lewat HTTP
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // QR invoice dan pemindaian QR check-in
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.11.0")

// Konversi JSON
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

// Upload foto
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
