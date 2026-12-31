import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Chưa có google-services.json thì app vẫn build, chỉ không đăng nhập Google được (học ở chế độ khách).
if (file("google-services.json").exists()) apply(plugin = libs.plugins.google.services.get().pluginId)

/**
 * Project Firebase thứ hai chỉ dùng cho Gemini (xem README). Đọc tay thay vì dùng plugin google-services vì plugin chỉ nhận một project.
 * Không có tệp thì mọi giá trị rỗng và Gemini gọi qua project chính; tệp sai thì dừng build, kẻo app gọi nhầm project.
 */
fun aiProject(packageName: String): Map<String, String> {
    val config = file("google-services-ai.json")
    val names = listOf("AI_PROJECT_ID", "AI_APP_ID", "AI_API_KEY", "AI_SENDER_ID")
    if (!config.exists()) return names.associateWith { "" }
    // lời báo chỉ nêu tên trường: giá trị trong tệp không được lọt vào log build
    fun fail(why: String): Nothing = throw GradleException("app/${config.name}: $why")
    fun Any?.child(name: String) = (this as? Map<*, *>)?.get(name)
    fun required(value: Any?, path: String) = (value as? String)?.takeIf { it.isNotBlank() } ?: fail("thiếu $path")

    val root = runCatching { JsonSlurper().parse(config, "UTF-8") }.getOrNull() ?: fail("không đọc được JSON")
    val info = root.child("project_info")
    val client = (root.child("client") as? List<*>).orEmpty()
        .firstOrNull { it.child("client_info").child("android_client_info").child("package_name") == packageName }
        ?: fail("thiếu mục client có package_name = $packageName")
    val values = listOf(
        required(info.child("project_id"), "project_info.project_id"),
        required(client.child("client_info").child("mobilesdk_app_id"), "client.client_info.mobilesdk_app_id"),
        required((client.child("api_key") as? List<*>)?.firstOrNull().child("current_key"), "client.api_key.current_key"),
        required(info.child("project_number"), "project_info.project_number"),
    )
    return names.zip(values).toMap()
}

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

        aiProject(applicationId!!).forEach { (name, value) ->
            buildConfigField("String", name, "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\"")
        }
    }

    buildTypes {
        debug {
            // Bản debug có thể nối Firestore Emulator trên máy tính (xem firebase/README.md):
            //   adb reverse tcp:8080 tcp:8080 && ./gradlew installDebug -PfirestoreEmulator=127.0.0.1:8080
            buildConfigField("String", "FIRESTORE_EMULATOR", "\"${providers.gradleProperty("firestoreEmulator").getOrElse("")}\"")
            // APK demo dùng chung một debug token App Check cho mọi máy (xem README, mục "APK demo"):
            //   ./gradlew assembleDebug -PaiDebugToken=<token>
            buildConfigField("String", "AI_DEBUG_TOKEN", "\"${providers.gradleProperty("aiDebugToken").getOrElse("")}\"")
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
    implementation(libs.firebase.ai)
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