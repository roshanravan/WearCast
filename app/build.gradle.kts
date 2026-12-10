plugins { id("com.android.application") version "8.7.3"; id("org.jetbrains.kotlin.android") version "2.0.21"; id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" }
android { namespace = "com.wearcast.app"; compileSdk = 35
 defaultConfig { applicationId = "com.wearcast.app"; minSdk = 29; targetSdk = 35; versionCode = 10; versionName = "1.5.0"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
 if (System.getenv("WEARCAST_KEYSTORE") != null) {
 signingConfigs { create("persistent") { storeFile = file(System.getenv("WEARCAST_KEYSTORE")); storePassword = System.getenv("WEARCAST_STORE_PASSWORD"); keyAlias = "wearcast"; keyPassword = System.getenv("WEARCAST_STORE_PASSWORD") } }
 buildTypes { getByName("release") { signingConfig = signingConfigs.getByName("persistent") } }
 }
 buildFeatures { compose = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("com.google.zxing:core:3.5.3"); androidTestImplementation("androidx.test:runner:1.6.2"); androidTestImplementation("junit:junit:4.13.2"); testImplementation("junit:junit:4.13.2"); testImplementation("org.json:json:20240303"); implementation("androidx.work:work-runtime-ktx:2.10.0"); implementation("androidx.activity:activity-compose:1.10.1"); implementation("androidx.compose.material3:material3:1.3.2"); implementation("androidx.compose.foundation:foundation:1.7.8"); implementation("androidx.compose.ui:ui:1.7.8") }