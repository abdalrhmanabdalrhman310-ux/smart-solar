// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.google.services) apply false
}

tasks.register("exportSmartSolarApk") {
  dependsOn(":app:assembleDebug")
  val src = layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk").asFile
  val dst = layout.projectDirectory.file("SmartSolar.apk").asFile
  doLast {
    src.copyTo(dst, overwrite = true)
    println("SmartSolar.apk updated: ${dst.length()} bytes")
  }
}
