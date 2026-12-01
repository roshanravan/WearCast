plugins { id("com.android.application") version "8.7.3"; id("org.jetbrains.kotlin.android") version "2.0.21"; id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" }
android { namespace = "com.wearcast.app"; compileSdk = 35
 defaultConfig { applicationId = "com.wearcast.app"; minSdk = 29; targetSdk = 35; versionCode = 2; versionName = "0.2.0" }
 buildFeatures { compose = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("androidx.activity:activity-compose:1.10.1"); implementation("androidx.compose.material3:material3:1.3.2"); implementation("androidx.compose.foundation:foundation:1.7.8"); implementation("androidx.compose.ui:ui:1.7.8") }