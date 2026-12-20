import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps =
  Properties().apply {
    if (keystorePropsFile.exists()) {
      keystorePropsFile.inputStream().use { load(it) }
    }
  }
val releaseKeystoreFile = keystoreProps.getProperty("storeFile")?.let { rootProject.file(it) }

android {
  namespace = "com.zmszm.lightlauncher"
  compileSdk = 36
  defaultConfig {
    applicationId = "com.zmszm.lightlauncher"
    minSdk = 31
    targetSdk = 36
    versionCode = 2
    versionName = "0.0.2"
  }

  signingConfigs {
    create("release") {
      if (releaseKeystoreFile != null && releaseKeystoreFile.exists()) {
        storeFile = releaseKeystoreFile
        storePassword = keystoreProps.getProperty("storePassword")
        keyAlias = keystoreProps.getProperty("keyAlias")
        keyPassword = keystoreProps.getProperty("keyPassword")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      if (releaseKeystoreFile != null && releaseKeystoreFile.exists()) {
        signingConfig = signingConfigs.getByName("release")
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  splits {
    abi {
      isEnable = true
      reset()
      include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
      isUniversalApk = false
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.activity.compose)

  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.material3)
  implementation("io.github.kyant0:backdrop:1.0.6")

  debugImplementation(libs.androidx.compose.ui.tooling)
}

// backdrop's transitive shapes artifact pulls JetBrains' Compose aliases (which redirect to newer
// androidx compose). The Android classes only use androidx APIs already provided by our Compose BOM.
configurations.configureEach {
  exclude(group = "org.jetbrains.compose.foundation")
  exclude(group = "org.jetbrains.compose.ui")
  exclude(group = "org.jetbrains.compose.runtime")
}
