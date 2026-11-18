// Top-level build file for Tudastar v4
// A Google Drive zárolási hibák megelőzésére helyben a C:/temp-be építünk (CI-n marad a build/)
if (System.getenv("CI") == null) layout.buildDirectory.set(file("C:/temp/tudastar_build/root"))

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose.multiplatform) apply false
}
