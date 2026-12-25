plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Chưa có google-services.json thì app vẫn build, chỉ không đăng nhập Google được (học ở chế độ khách).
if (file("google-services.json").exists()) apply(plugin = libs.plugins.google.services.get().pluginId)

android {
    namespace = "com.example.studyheros"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.englishstudyapp" // giữ nguyên: đã đăng ký trong Firebase (google-services.json)
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Bản debug có thể nối Firestore Emulator trên máy tính (xem firebase/README.md):
            //   adb reverse tcp:8080 tcp:8080 && ./gradlew installDebug -PfirestoreEmulator=127.0.0.1:8080
            buildConfigField("String", "FIRESTORE_EMULATOR", "\"${providers.gradleProperty("firestoreEmulator").getOrElse("")}\"")
        }
        release {
            buildConfigField("String", "FIRESTORE_EMULATOR", "\"\"")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    sourceSets {
        // schema Room đã xuất, dùng cho test migration
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.ai) // nhận xét câu trả lời bằng Gemini (Firebase AI Logic)
    debugImplementation(libs.firebase.appcheck.debug)
    releaseImplementation(libs.firebase.appcheck.playintegrity)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    constraints {
        // room-testing (test migration) cần kotlinx-serialization ≥ 1.8; app đang kéo bản 1.7.3 nên nâng cả app cho khớp
        implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.8.1")
    }
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.org.json) // org.json thật cho unit test (bản trong android.jar chỉ là vỏ)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}