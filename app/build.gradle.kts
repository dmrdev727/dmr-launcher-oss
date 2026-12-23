import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "io.github.dmrdev727.dmrlauncher.oss"
    minSdk = 24
    targetSdk = 37
    versionCode = 261
    versionName = "261.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    create("release") {
      // Verbose configuration for Google Play release signing:
      // Locates the uploaded keystore file (my-upload-key.jks) in the project root or specified path.
      val keystorePath = System.getenv("KEYSTORE_PATH")
      val rootKeystore = file("${rootDir}/my-upload-key.jks")
      val projectKeystore = file("my-upload-key.jks")
      val uploadKeyFile = when {
        keystorePath != null && file(keystorePath).exists() -> file(keystorePath)
        rootKeystore.exists() -> rootKeystore
        projectKeystore.exists() -> projectKeystore
        else -> null
      }

      if (uploadKeyFile != null && uploadKeyFile.exists()) {
        storeFile = uploadKeyFile
        storePassword = System.getenv("STORE_PASSWORD") ?: System.getenv("KEYSTORE_PASSWORD") ?: "dmrlauncher"
        keyAlias = System.getenv("KEY_ALIAS") ?: "upload"
        keyPassword = System.getenv("KEY_PASSWORD") ?: System.getenv("STORE_PASSWORD") ?: "dmrlauncher"
      } else {
        // Fallback to the local debug keystore if the upload keystore is absent
        storeFile = file("${rootDir}/debug.keystore")
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
      }
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
        isCrunchPngs = true
        isMinifyEnabled = true
        isShrinkResources = true
        ndk {
          debugSymbolLevel = "FULL"
        }
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        val keystorePath = System.getenv("KEYSTORE_PATH")
        val hasUploadKey = (keystorePath != null && file(keystorePath).exists()) ||
          file("${rootDir}/my-upload-key.jks").exists() ||
          file("my-upload-key.jks").exists()
        if (hasUploadKey) {
          signingConfig = signingConfigs.getByName("release")
        }
        vcsInfo {
          // Exclude Git dirty/commit metadata from release APKs so prebuild edits do not break F-Droid reproducibility
          include = false
        }
      }
    debug { signingConfig = signingConfigs.getByName("debugConfig") }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  dependenciesInfo {
    // Disable encrypted Google Play dependency metadata block for F-Droid and reproducible builds
    includeInApk = false
    includeInBundle = false
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.fragment.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room3.runtime)
  implementation(libs.androidx.sqlite.framework)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room3.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

abstract class CopyReleaseBundleTask : DefaultTask() {
  @get:Internal
  abstract val buildDir: DirectoryProperty

  @get:Internal
  abstract val outputDir: DirectoryProperty

  @get:Internal
  abstract val rootDirectory: DirectoryProperty

  @get:Input
  abstract val versionCodeProp: Property<Int>

  @TaskAction
  fun copyBundle() {
    val vCode = versionCodeProp.get()
    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val outDir = outputDir.get().asFile
    val rootDirFile = rootDirectory.get().asFile
    outDir.mkdirs()

    val foundAabs = buildDir.get().asFile.walkTopDown()
      .filter { it.isFile && it.extension == "aab" && (it.name.contains("release") || it.name.contains("app") || it.name.contains("bundle")) }
      .toList()
    val targetAab = foundAabs.filter { it.length() > 0 }.maxByOrNull { it.lastModified() }
    if (targetAab != null) {
      val destFile = File(outDir, "app-release.aab")
      if (targetAab.canonicalPath != destFile.canonicalPath) {
        targetAab.copyTo(destFile, overwrite = true)
      }
      val fileName = "DMR_Launcher_OSS_${vCode}_${dateStr}.aab"
      val destRootFile = File(rootDirFile, fileName)
      val tempFile = File(rootDirFile, "${fileName}.tmp")
      targetAab.copyTo(tempFile, overwrite = true)
      if (!tempFile.renameTo(destRootFile)) {
        tempFile.copyTo(destRootFile, overwrite = true)
        tempFile.delete()
      }
      destRootFile.setReadable(true, false)

      // Ensure only the single latest release AAB is retained in root
      rootDirFile.listFiles()?.filter { it.isFile && it.name.startsWith("DMR_Launcher_OSS_") && it.name.endsWith(".aab") && it.name != fileName }
        ?.forEach { it.delete() }

      println("Successfully copied release AAB: $fileName (${destRootFile.length()} bytes) from ${targetAab.absolutePath}")
    }
  }
}

val copyReleaseBundleTask = tasks.register<CopyReleaseBundleTask>("copyReleaseBundleAab") {
  buildDir.set(layout.buildDirectory)
  outputDir.set(layout.buildDirectory.dir("outputs/bundle/release"))
  rootDirectory.set(layout.projectDirectory.dir(".."))
  versionCodeProp.set(android.defaultConfig.versionCode ?: 205)
}

tasks.matching { it.name == "bundleRelease" }.configureEach {
  finalizedBy(copyReleaseBundleTask)
}



