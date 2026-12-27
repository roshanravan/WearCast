plugins { id("com.android.application") version "8.7.3"; id("org.jetbrains.kotlin.android") version "2.0.21"; id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" }
android { namespace = "com.wearcast.app"; compileSdk = 36
 defaultConfig { applicationId = "com.wearcast.app"; minSdk = 29; targetSdk = 36; versionCode = 22; versionName = "1.7.1"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
 val productionKeystore = providers.environmentVariable("WEARCAST_KEYSTORE").orNull
 val githubSigning = productionKeystore?.let { path ->
     signingConfigs.create("persistent") {
         storeFile = file(path)
         storePassword = providers.environmentVariable("WEARCAST_STORE_PASSWORD").orNull
         keyAlias = "wearcast"
         keyPassword = storePassword
     }
 }
 flavorDimensions += "distribution"
 productFlavors {
     create("github") {
         dimension = "distribution"
         signingConfig = githubSigning
         buildConfigField("String", "DISTRIBUTION_CHANNEL", "\"GitHub\"")
     }
     create("foss") {
         dimension = "distribution"
         buildConfigField("String", "DISTRIBUTION_CHANNEL", "\"F-Droid\"")
     }
     create("play") {
         dimension = "distribution"
         buildConfigField("String", "DISTRIBUTION_CHANNEL", "\"Google Play\"")
     }
     create("samsung") {
         dimension = "distribution"
         buildConfigField("String", "DISTRIBUTION_CHANNEL", "\"Galaxy Store\"")
     }
 }
 sourceSets {
     named("foss") {
         java.srcDirs("src/store/java", "src/support/java")
         res.srcDir("src/support/res")
     }
     named("github") {
         java.srcDirs("src/cloud/java", "src/support/java", "src/cloudSupport/java")
         res.srcDir("src/support/res")
     }
     named("play") {
         java.srcDir("src/cloud/java")
     }
     named("samsung") {
         java.srcDirs("src/store/java", "src/cloud/java", "src/support/java", "src/cloudSupport/java")
         res.srcDir("src/support/res")
     }
 }
 buildFeatures { compose = true; buildConfig = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("com.google.zxing:core:3.5.3"); androidTestImplementation("androidx.test:runner:1.6.2"); androidTestImplementation("junit:junit:4.13.2"); testImplementation("junit:junit:4.13.2"); testImplementation("org.json:json:20240303"); implementation("androidx.work:work-runtime-ktx:2.10.0"); implementation("androidx.activity:activity-compose:1.10.1"); implementation("androidx.compose.material3:material3:1.3.2"); implementation("androidx.compose.foundation:foundation:1.7.8"); implementation("androidx.compose.ui:ui:1.7.8") }
dependencies {
    implementation("androidx.window:window:1.3.0")
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.7.8")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.7.8")
}
