import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// A Google Drive zárolási hibák megelőzésére a build könyvtárat a C:/temp-be irányítjuk (CI-n marad a helyi build/)
if (System.getenv("CI") == null) layout.buildDirectory.set(file("C:/temp/tudastar_build/shared"))

/** Az Android app eszközei (tananyag JSON, térkép, hangok) – a webes változat ezeket statikus fájlként kapja. */
val appAssets = rootProject.file("app/src/main/assets")
val appSounds = rootProject.file("app/src/main/res/raw")

/** A tananyagfájlok listája a webes változatnak (a böngésző nem tud könyvtárat listázni). */
val generateWebContentIndex by tasks.registering {
    val outDir = layout.buildDirectory.dir("generated/webContent")
    inputs.dir(appAssets.resolve("content"))
    inputs.dir(appAssets.resolve("content_2felev"))
    outputs.dir(outDir)
    doLast {
        fun list(dir: String) = appAssets.resolve(dir).listFiles { f -> f.name.endsWith(".json") }
            .orEmpty().map { it.name }.sorted().joinToString(",") { "\"$it\"" }
        val file = outDir.get().file("content/index.json").asFile
        file.parentFile.mkdirs()
        file.writeText("{\"content\":[${list("content")}],\"content_2felev\":[${list("content_2felev")}]}")
    }
}

kotlin {
    android {
        namespace = "com.example.tudastar.shared"
        compileSdk = 37
        minSdk = 26
        androidResources { enable = true }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "tudastar"
        browser {
            commonWebpackConfig {
                outputFileName = "tudastar.js"
            }
        }
        binaries.executable()
    }

    compilerOptions {
        freeCompilerArgs.addAll("-Xexpect-actual-classes")
        optIn.addAll(
            "kotlin.time.ExperimentalTime",
            "kotlin.uuid.ExperimentalUuidApi",
            "kotlin.io.encoding.ExperimentalEncodingApi",
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.foundation.layout.ExperimentalLayoutApi",
            "androidx.compose.ui.ExperimentalComposeUiApi",
            "kotlin.js.ExperimentalWasmJsInterop",
        )
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui)
            api(libs.compose.material3)
            api(libs.compose.material.icons.extended)
            api(libs.compose.components.resources)
            implementation(libs.compose.ui.backhandler)
            api(libs.navigation.compose)
            api(libs.lifecycle.viewmodel.compose)
            api(libs.lifecycle.runtime.compose)
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.datetime)
            api(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
        }
        wasmJsMain {
            dependencies {
                implementation(libs.kotlinx.browser)
            }
            resources.srcDir(appAssets)
            resources.exclude("db/**")
            resources.srcDir(appSounds)
            resources.srcDir(generateWebContentIndex)
            // Licencek (Nunito, Natural Earth, Twemoji, DejaVu) a közzétett oldal mellé
            resources.srcDir(rootProject.file("licenses"))
        }
    }
}

compose.resources {
    packageOfResClass = "com.example.tudastar.resources"
    publicResClass = true
}
