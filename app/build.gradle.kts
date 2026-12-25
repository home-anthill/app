import com.android.build.api.dsl.ApplicationBuildType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

fun loadProperties(name: String): Properties {
  val properties = Properties()
  val file = rootProject.file(name)
  if (file.exists()) {
    file.inputStream().use(properties::load)
  }
  return properties
}

fun oauthProperties(vararg overlayFiles: String): Properties {
  val properties = loadProperties("secrets.defaults.properties")
  properties.putAll(loadProperties("secrets.properties"))
  overlayFiles.forEach { properties.putAll(loadProperties(it)) }
  return properties
}

fun Properties.requiredProperty(name: String): String =
  getProperty(name)?.trim().orEmpty()

fun buildConfigString(value: String): String =
  "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

fun ApplicationBuildType.configureOAuthCallback(properties: Properties) {
  manifestPlaceholders["oauthCallbackScheme"] = properties.requiredProperty("OAUTH_CALLBACK_SCHEME")
  manifestPlaceholders["oauthCallbackHost"] = properties.requiredProperty("OAUTH_CALLBACK_HOST")
  manifestPlaceholders["oauthCallbackPath"] = properties.requiredProperty("OAUTH_CALLBACK_PATH")
  manifestPlaceholders["debugOauthCallbackScheme"] = properties.requiredProperty("DEBUG_OAUTH_CALLBACK_SCHEME")
  manifestPlaceholders["debugOauthCallbackHost"] = properties.requiredProperty("DEBUG_OAUTH_CALLBACK_HOST")
  manifestPlaceholders["debugOauthCallbackPort"] = properties.requiredProperty("DEBUG_OAUTH_CALLBACK_PORT")
  manifestPlaceholders["debugOauthCallbackPath"] = properties.requiredProperty("DEBUG_OAUTH_CALLBACK_PATH")

  buildConfigField("String", "OAUTH_CALLBACK_SCHEME", buildConfigString(properties.requiredProperty("OAUTH_CALLBACK_SCHEME")))
  buildConfigField("String", "OAUTH_CALLBACK_HOST", buildConfigString(properties.requiredProperty("OAUTH_CALLBACK_HOST")))
  buildConfigField("String", "OAUTH_CALLBACK_PORT", buildConfigString(properties.requiredProperty("OAUTH_CALLBACK_PORT")))
  buildConfigField("String", "OAUTH_CALLBACK_PATH", buildConfigString(properties.requiredProperty("OAUTH_CALLBACK_PATH")))
  buildConfigField("String", "DEBUG_OAUTH_CALLBACK_SCHEME", buildConfigString(properties.requiredProperty("DEBUG_OAUTH_CALLBACK_SCHEME")))
  buildConfigField("String", "DEBUG_OAUTH_CALLBACK_HOST", buildConfigString(properties.requiredProperty("DEBUG_OAUTH_CALLBACK_HOST")))
  buildConfigField("String", "DEBUG_OAUTH_CALLBACK_PORT", buildConfigString(properties.requiredProperty("DEBUG_OAUTH_CALLBACK_PORT")))
  buildConfigField("String", "DEBUG_OAUTH_CALLBACK_PATH", buildConfigString(properties.requiredProperty("DEBUG_OAUTH_CALLBACK_PATH")))
}

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.ksp)
  alias(libs.plugins.kover)
  alias(libs.plugins.google.services)
  alias(libs.plugins.secrets)
  // Enable Kotlin Parcelize plugin
  id("kotlin-parcelize")
}

android {
  namespace = "eu.homeanthill"
  compileSdk {
    version = release(37) {
      minorApiLevel = 1
    }
  }

  defaultConfig {
    applicationId = "eu.homeanthill"
    minSdk = 33
    targetSdk = 37
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  buildTypes {
    getByName("release") {
      isMinifyEnabled = true
      isDebuggable = false
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // TODO change signingConfig to create a real release build
      signingConfig = signingConfigs.getByName("debug")
      configureOAuthCallback(oauthProperties("release.properties"))
    }
    create("staging") {
      isMinifyEnabled = true
      isDebuggable = false
      isShrinkResources = true
      versionNameSuffix = "-staging"
      signingConfig = signingConfigs.getByName("debug")
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      configureOAuthCallback(oauthProperties("staging.properties"))
    }
    getByName("debug") {
      isMinifyEnabled = false
      isDebuggable = true
      versionNameSuffix = "-debug"
      configureOAuthCallback(oauthProperties())
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    buildConfig = true
    compose = true
  }

  testOptions {
    unitTests.isReturnDefaultValues = true
  }
}

kotlin {
  compilerOptions {
    jvmTarget = JvmTarget.fromTarget("11")
  }
}

dependencies {
  implementation(libs.androidx.compose.ui)
  // Security
  implementation(libs.security.crypto)

  // Core
  implementation(libs.androidx.core.ktx)

  // Lifecycle
  implementation(libs.androidx.lifecycle.runtime.ktx)

  // Compose & Material
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.ui)
  implementation(libs.androidx.ui.graphics)
  implementation(libs.androidx.ui.tooling.preview)
  implementation(libs.androidx.material3)
  implementation(libs.androidx.material.icons.extended)
  implementation(libs.androidx.navigation.compose)

  // Android work runtime
  implementation(libs.androidx.work.runtime)
  implementation(libs.kotlinx.coroutines.playservices)
  implementation(libs.insert.koin.workmanager)

  // coil image library
  implementation(libs.coil.compose)
  implementation(libs.coil.network.okhttp)

  // Retrofit
  implementation(libs.retrofit)
  implementation(libs.converter.gson)
  implementation(libs.logging.interceptor)
  implementation(libs.urlconnection)

  // Koin
  implementation(libs.koin.core)
  implementation(libs.koin.android)
  implementation(libs.koin.androidx.compose)

  // Firebase
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.messaging)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.analytics)

  // Accompanist (permission library)
  implementation(libs.accompanist.permissions)

  // Test
  testImplementation(libs.junit)
  testImplementation(libs.mockk)
  testImplementation(libs.kotlinx.coroutines.test)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.ui.test.junit4)
  androidTestImplementation(libs.koin.test)

  debugImplementation(libs.androidx.ui.tooling)
  debugImplementation(libs.androidx.ui.test.manifest)
}

secrets {
  propertiesFileName = "secrets.properties"
  // A properties file containing default secret values. This file can be
  // checked in version control.
  defaultPropertiesFileName = "secrets.defaults.properties"
  ignoreList.add("OAUTH_CALLBACK_SCHEME")
  ignoreList.add("OAUTH_CALLBACK_HOST")
  ignoreList.add("OAUTH_CALLBACK_PORT")
  ignoreList.add("OAUTH_CALLBACK_PATH")
  ignoreList.add("DEBUG_OAUTH_CALLBACK_SCHEME")
  ignoreList.add("DEBUG_OAUTH_CALLBACK_HOST")
  ignoreList.add("DEBUG_OAUTH_CALLBACK_PORT")
  ignoreList.add("DEBUG_OAUTH_CALLBACK_PATH")
}
