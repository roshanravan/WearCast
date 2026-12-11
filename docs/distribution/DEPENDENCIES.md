# Resolved distribution dependencies

## v1.5 SmartScan dependency changes

This is a dependency change note. The resolved inventory below records the earlier distribution checkpoint. Current runtime builds add Tesseract4Android 4.9.0 from the upstream JitPack coordinate and OkHttp 4.12.0 from Maven Central. OkHttp is used for manufacturer pages on all editions. OpenRouter recognition code is present in GitHub, Samsung and Play editions and excluded at source-set level from FOSS. Future F-Droid submission still needs the updated full graph, the native wrapper build provenance and a reproducible signed replay.

The bundled English training data is upstream tessdata_fast 4.1.0 with SHA-256 `7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2`. The upstream Tesseract4Android AAR evaluated here has SHA-256 `bce5d6413a1a5ae3d7240033fbbc851ba3217d0a08d9769400e17a077f42cb2a`. The four ABI coverage is preserved. The 64-bit OCR libraries advertise 16 KiB-aligned ELF load segments. The 32-bit entries advertise 4 KiB alignment. Test installations on Android 15 x86-64 with 4 KiB and 16 KiB pages both ran Tesseract successfully. Current universal unsigned release APKs are approximately 52.6 MB decimal because they include native OCR for all four ABIs. [Attribution](../../NOTICE) · [Tesseract4Android 4.9.0](https://github.com/adaptech-cz/Tesseract4Android/releases/tag/4.9.0) · [English model source](https://github.com/tesseract-ocr/tessdata_fast/tree/4.1.0)

## Current FOSS runtime reconciliation

Gradle 8.13 resolved 98 versioned components from `fossReleaseRuntimeClasspath` on December 10, 2026. Compared with the preceding inventory, six selected coordinates need new rows. Their license evidence is below. The earlier inventory includes other build, test and edition scopes.

| Resolved addition | License evidence |
|---|---|
| `com.squareup.okhttp3:okhttp:4.12.0` | Apache 2.0, artifact POM |
| `com.squareup.okio:okio:3.6.0` and `com.squareup.okio:okio-jvm:3.6.0` | Apache 2.0, both artifact POMs |
| `org.jetbrains.kotlin:kotlin-stdlib-jdk7:1.9.10` and `org.jetbrains.kotlin:kotlin-stdlib-jdk8:1.9.10` | Apache 2.0, both artifact POMs |
| `cz.adaptech.tesseract4android:tesseract4android:4.9.0` | Apache 2.0, upstream source and notices. The combined native distribution also carries upstream library notices. |

The [OSV advisory service](https://osv.dev/) returned no matching Maven advisories in a targeted check for OkHttp 4.12.0, ZXing Core 3.5.3, AndroidX Work Runtime KTX 2.10.0 and Tesseract4Android 4.9.0. This lookup covers those coordinate names and advisory records only. Resolve native source provenance and check its separately packaged libraries during F-Droid verification. [Tesseract4Android source](https://github.com/adaptech-cz/Tesseract4Android/tree/4.9.0) · [Packaged notices](../../NOTICE).

The FOSS APK built at `fb23b71` contains byte-identical copies of all 16 native OCR entries in the recorded 4.9.0 AAR. For each of four ABIs, these are `libjpeg.so`, `libleptonica.so`, `libpngx.so` and `libtesseract.so`. The fifth library per ABI, `libandroidx.graphics.path.so`, is from AndroidX. The APK also contains the English training data and upstream OCR notices under `assets/ocr/`. The upstream tag attributes the native OCR stack to Tesseract 5.5.1, Leptonica 1.85.0, libjpeg v9f and libpng 1.6.48. This traces the shipped bits to the dependency artifact and its declared source version. It does not independently rebuild that AAR. [Upstream release](https://github.com/adaptech-cz/Tesseract4Android/releases/tag/4.9.0) · [Native CMake sources](https://github.com/adaptech-cz/Tesseract4Android/blob/4.9.0/tesseract4android/src/main/cpp/CMakeLists.txt).

F-Droid’s inclusion policy, checked December 10, 2026, lists JitPack among repositories that may supply freely licensed prebuilt dependencies under specified conditions. Maintainers still review license, source availability and recipe acceptance. Submit the exact AAR hash and source links with the packaging request. [F-Droid inclusion policy](https://f-droid.org/docs/Inclusion_Policy/#build-transparency-and-reproducibility).

## Previous resolved dependency snapshot

Snapshot from Gradle 8.13 on December 10, 2026. Direct means a resolver root edge, including plugin markers and injected test tooling. Each entry is an exact resolved component, including non-payload marker artifacts. Licenses are POM declarations, inherited from a cached parent where flagged. Unresolved license declarations require verification against the exact source before store submission. Android SDK, JDK and Gradle distributions sit outside Maven resolution.

All four release runtime graphs select identical dependencies. The edition split changes app code and the manifest. Build and test tools are separate scopes.

| Resolved component | Scope and relationship | License evidence | Classification |
| --- | --- | --- | --- |
| `androidx.activity:activity-compose:1.10.1` | github direct, foss direct, play direct, samsung direct, unitTest direct | The Apache Software License, Version 2.0 | FOSS |
| `androidx.activity:activity-ktx:1.10.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.activity:activity:1.10.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.annotation:annotation-experimental:1.4.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.annotation:annotation-jvm:1.8.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive, instrumentation direct | The Apache Software License, Version 2.0 | FOSS |
| `androidx.annotation:annotation:1.8.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive, instrumentation direct | The Apache Software License, Version 2.0 | FOSS |
| `androidx.arch.core:core-common:2.2.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.arch.core:core-runtime:2.2.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.autofill:autofill:1.0.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.collection:collection-jvm:1.4.4` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.collection:collection-ktx:1.4.4` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.collection:collection:1.4.4` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.animation:animation-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.animation:animation-core-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.animation:animation-core:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.animation:animation:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.foundation:foundation-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.foundation:foundation-layout-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.foundation:foundation-layout:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.foundation:foundation:1.7.8` | github direct, foss direct, play direct, samsung direct, unitTest direct | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.material3:material3-android:1.3.2` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.material3:material3:1.3.2` | github direct, foss direct, play direct, samsung direct, unitTest direct | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.material:material-icons-core-android:1.6.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.material:material-icons-core:1.6.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.material:material-ripple-android:1.7.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.material:material-ripple:1.7.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.runtime:runtime-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.runtime:runtime-saveable-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.runtime:runtime-saveable:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.runtime:runtime:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-geometry-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-geometry:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-graphics-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-graphics:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-text-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-text:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-unit-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-unit:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-util-android:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui-util:1.7.8` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.compose.ui:ui:1.7.8` | github direct, foss direct, play direct, samsung direct, unitTest direct | The Apache Software License, Version 2.0 | FOSS |
| `androidx.concurrent:concurrent-futures-ktx:1.1.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.concurrent:concurrent-futures:1.1.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.core:core-ktx:1.13.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.core:core-viewtree:1.0.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.core:core:1.13.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.customview:customview-poolingcontainer:1.0.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.databinding:databinding-common:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `androidx.databinding:databinding-compiler-common:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `androidx.emoji2:emoji2:1.3.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.graphics:graphics-path:1.0.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.interpolator:interpolator:1.0.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-common-java8:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-common-jvm:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-common:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-livedata-core-ktx:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-livedata-core:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-livedata:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-process:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-runtime-android:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-runtime-compose-android:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-runtime-compose:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-runtime-ktx-android:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-runtime-ktx:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-runtime:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-service:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-viewmodel-android:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-viewmodel-savedstate:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.lifecycle:lifecycle-viewmodel:2.8.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.profileinstaller:profileinstaller:1.4.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.room:room-common:2.6.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.room:room-ktx:2.6.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.room:room-runtime:2.6.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.savedstate:savedstate-ktx:1.2.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.savedstate:savedstate:1.2.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.sqlite:sqlite-framework:2.4.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.sqlite:sqlite:2.4.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.startup:startup-runtime:1.1.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.test.services:storage:1.5.0` | instrumentation transitive | The Apache Software License, Version 2.0 | FOSS, test only |
| `androidx.test:monitor:1.7.2` | instrumentation transitive | The Apache Software License, Version 2.0 | FOSS, test only |
| `androidx.test:runner:1.6.2` | instrumentation direct | The Apache Software License, Version 2.0 | FOSS, test only |
| `androidx.tracing:tracing-ktx:1.2.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.tracing:tracing:1.2.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive, instrumentation direct | The Apache Software License, Version 2.0 | FOSS |
| `androidx.versionedparcelable:versionedparcelable:1.1.1` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `androidx.work:work-runtime-ktx:2.10.0` | github direct, foss direct, play direct, samsung direct, unitTest direct | The Apache Software License, Version 2.0 | FOSS |
| `androidx.work:work-runtime:2.10.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `com.android.application:com.android.application.gradle.plugin:8.7.3` | buildPlugins direct | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.databinding:baseLibrary:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.analytics-library:crash:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.analytics-library:protos:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.analytics-library:shared:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.analytics-library:tracker:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build.jetifier:jetifier-core:1.0.0-beta10` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build.jetifier:jetifier-processor:1.0.0-beta10` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:aapt2-proto:8.7.3-12006047` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:aaptcompiler:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:apksig:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:apkzlib:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:builder-model:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:builder-test-api:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:builder:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:bundletool:1.17.1` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:gradle-api:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:gradle-settings-api:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:gradle:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:manifest-merger:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.build:transform-api:2.0.0-deprecated-use-gradle-api` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.ddms:ddmlib:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.layoutlib:layoutlib-api:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.lint:lint-model:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.lint:lint-typedef-remover:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.utp:android-device-provider-ddmlib-proto:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.utp:android-device-provider-gradle-proto:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.utp:android-device-provider-profile-proto:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.utp:android-test-plugin-host-additional-test-output-proto:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.utp:android-test-plugin-host-apk-installer-proto:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.utp:android-test-plugin-host-coverage-proto:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.utp:android-test-plugin-host-emulator-control-proto:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.utp:android-test-plugin-host-logcat-proto:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.utp:android-test-plugin-host-retention-proto:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools.utp:android-test-plugin-result-listener-gradle-proto:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools:annotations:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools:common:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools:dvlib:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools:repository:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools:sdk-common:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android.tools:sdklib:31.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android:signflinger:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.android:zipflinger:8.7.3` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.google.android:annotations:4.1.1.4` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `com.google.api.grpc:proto-google-common-protos:2.17.0` | buildPlugins transitive | Apache-2.0 | FOSS, build only |
| `com.google.auto.value:auto-value-annotations:1.6.2` | buildPlugins transitive | Apache 2.0 (inherited POM) | FOSS, build only |
| `com.google.code.findbugs:jsr305:3.0.2` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.google.code.gson:gson:2.10.1` | buildPlugins transitive | Apache-2.0 | FOSS, build only |
| `com.google.crypto.tink:tink:1.7.0` | buildPlugins transitive | Apache License, Version 2.0 | FOSS, build only |
| `com.google.dagger:dagger:2.28.3` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `com.google.errorprone:error_prone_annotations:2.18.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `com.google.flatbuffers:flatbuffers-java:1.12.0` | buildPlugins transitive | Apache License V2.0 | FOSS, build only |
| `com.google.guava:failureaccess:1.0.1` | buildPlugins transitive | The Apache Software License, Version 2.0 (inherited POM) | FOSS, build only |
| `com.google.guava:guava:32.0.1-jre` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `com.google.guava:listenablefuture:1.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 (inherited POM) | FOSS |
| `com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava` | buildPlugins transitive | The Apache Software License, Version 2.0 (inherited POM) | FOSS, build only |
| `com.google.j2objc:j2objc-annotations:2.8` | buildPlugins transitive | Apache License, Version 2.0 | FOSS, build only |
| `com.google.jimfs:jimfs:1.1` | buildPlugins transitive | The Apache Software License, Version 2.0 (inherited POM) | FOSS, build only |
| `com.google.protobuf:protobuf-java-util:3.22.3` | buildPlugins transitive | BSD-3-Clause (inherited POM) | FOSS, build only |
| `com.google.protobuf:protobuf-java:3.22.3` | buildPlugins transitive | BSD-3-Clause (inherited POM) | FOSS, build only |
| `com.google.testing.platform:core-proto:0.0.9-alpha02` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `com.google.zxing:core:3.5.3` | github direct, foss direct, play direct, samsung direct, unitTest direct | The Apache Software License, Version 2.0 (inherited POM) | FOSS |
| `com.googlecode.juniversalchardet:juniversalchardet:1.0.3` | buildPlugins transitive | Mozilla Public License 1.1 (MPL 1.1) | FOSS, build only |
| `com.squareup:javapoet:1.10.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `com.squareup:javawriter:2.5.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `com.sun.activation:javax.activation:1.2.0` | buildPlugins transitive | CDDL/GPLv2+CE (inherited POM) | FOSS, build only |
| `com.sun.istack:istack-commons-runtime:3.0.8` | buildPlugins transitive | Eclipse Distribution License - v 1.0 (inherited POM) | FOSS, build only |
| `com.sun.xml.fastinfoset:FastInfoset:1.2.16` | buildPlugins transitive | Apache License, Version 2.0; Eclipse Distribution License - v 1.0 (inherited POM) | FOSS, build only |
| `commons-codec:commons-codec:1.11` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `commons-io:commons-io:2.13.0` | buildPlugins transitive | Apache-2.0 (inherited POM) | FOSS, build only |
| `commons-logging:commons-logging:1.2` | buildPlugins transitive | The Apache Software License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.grpc:grpc-api:1.57.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `io.grpc:grpc-context:1.57.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `io.grpc:grpc-core:1.57.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `io.grpc:grpc-netty:1.57.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `io.grpc:grpc-protobuf-lite:1.57.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `io.grpc:grpc-protobuf:1.57.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `io.grpc:grpc-stub:1.57.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `io.netty:netty-buffer:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.netty:netty-codec-http2:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.netty:netty-codec-http:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.netty:netty-codec-socks:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.netty:netty-codec:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.netty:netty-common:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.netty:netty-handler-proxy:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.netty:netty-handler:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.netty:netty-resolver:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.netty:netty-transport-native-unix-common:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.netty:netty-transport:4.1.93.Final` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `io.perfmark:perfmark-api:0.26.0` | buildPlugins transitive | Apache 2.0 | FOSS, build only |
| `jakarta.activation:jakarta.activation-api:1.2.1` | buildPlugins transitive | EDL 1.0 (inherited POM) | FOSS, build only |
| `jakarta.xml.bind:jakarta.xml.bind-api:2.3.2` | buildPlugins transitive | Eclipse Distribution License - v 1.0 (inherited POM) | FOSS, build only |
| `javax.annotation:javax.annotation-api:1.3.2` | buildPlugins transitive | CDDL + GPLv2 with classpath exception | FOSS, build only |
| `javax.inject:javax.inject:1` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `junit:junit:4.13.2` | unitTest direct, instrumentation direct | Eclipse Public License 1.0 | FOSS, test only |
| `net.java.dev.jna:jna-platform:5.6.0` | buildPlugins transitive | LGPL, version 2.1; Apache License v2.0 | FOSS, build only |
| `net.java.dev.jna:jna:5.6.0` | buildPlugins transitive | LGPL, version 2.1; Apache License v2.0 | FOSS, build only |
| `net.sf.jopt-simple:jopt-simple:4.9` | buildPlugins transitive | The MIT License | FOSS, build only |
| `net.sf.kxml:kxml2:2.3.0` | buildPlugins transitive | BSD style; Public Domain | FOSS, build only |
| `org.apache.commons:commons-compress:1.21` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `org.apache.httpcomponents:httpclient:4.5.14` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `org.apache.httpcomponents:httpcore:4.4.16` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `org.apache.httpcomponents:httpmime:4.5.6` | buildPlugins transitive | Apache License, Version 2.0 (inherited POM) | FOSS, build only |
| `org.bitbucket.b_c:jose4j:0.9.5` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `org.bouncycastle:bcpkix-jdk18on:1.77` | buildPlugins transitive | Bouncy Castle Licence | FOSS, build only |
| `org.bouncycastle:bcprov-jdk18on:1.77` | buildPlugins transitive | Bouncy Castle Licence | FOSS, build only |
| `org.bouncycastle:bcutil-jdk18on:1.77` | buildPlugins transitive | Bouncy Castle Licence | FOSS, build only |
| `org.checkerframework:checker-qual:3.33.0` | buildPlugins transitive | The MIT License | FOSS, build only |
| `org.codehaus.mojo:animal-sniffer-annotations:1.23` | buildPlugins transitive | MIT license (inherited POM) | FOSS, build only |
| `org.glassfish.jaxb:jaxb-runtime:2.3.2` | buildPlugins transitive | Eclipse Distribution License - v 1.0 (inherited POM) | FOSS, build only |
| `org.glassfish.jaxb:txw2:2.3.2` | buildPlugins transitive | Eclipse Distribution License - v 1.0 (inherited POM) | FOSS, build only |
| `org.hamcrest:hamcrest-core:1.3` | unitTest transitive, instrumentation transitive | New BSD License (inherited POM) | FOSS, test only |
| `org.jdom:jdom2:2.0.6` | buildPlugins transitive | Similar to Apache License but with the acknowledgment clause removed | FOSS, build only |
| `org.jetbrains.intellij.deps:trove4j:1.0.20200330` | buildPlugins transitive | GNU LESSER GENERAL PUBLIC LICENSE 2.1 | FOSS, build only |
| `org.jetbrains.kotlin.android:org.jetbrains.kotlin.android.gradle.plugin:2.0.21` | buildPlugins direct | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin.plugin.compose:org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.0.21` | buildPlugins direct | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:compose-compiler-gradle-plugin:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-build-statistics:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-build-tools-api:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-compiler-embeddable:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-compiler-runner:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-daemon-client:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-daemon-embeddable:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-gradle-plugin-annotations:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-gradle-plugin-api:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-gradle-plugin-idea-proto:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-gradle-plugin-idea:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-gradle-plugin-model:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-gradle-plugin:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-gradle-plugins-bom:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-klib-commonizer-api:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-native-utils:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-reflect:2.0.21` | buildPlugins direct | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-stdlib-common:2.0.21` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache License, Version 2.0 | FOSS |
| `org.jetbrains.kotlin:kotlin-stdlib-jdk7:1.8.22` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache License, Version 2.0 | FOSS |
| `org.jetbrains.kotlin:kotlin-stdlib-jdk7:1.9.20` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-stdlib-jdk8:1.8.22` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache License, Version 2.0 | FOSS |
| `org.jetbrains.kotlin:kotlin-stdlib-jdk8:1.9.20` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-stdlib:2.0.21` | github direct, foss direct, play direct, samsung direct, unitTest direct, instrumentation direct, buildPlugins direct | The Apache License, Version 2.0 | FOSS |
| `org.jetbrains.kotlin:kotlin-tooling-core:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-util-io:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlin:kotlin-util-klib:2.0.21` | buildPlugins transitive | The Apache License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `org.jetbrains.kotlinx:kotlinx-coroutines-bom:1.7.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.6.4` | buildPlugins transitive | The Apache Software License, Version 2.0 | FOSS, build only |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.7.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive | The Apache Software License, Version 2.0 | FOSS |
| `org.jetbrains:annotations:13.0` | buildPlugins direct | The Apache Software License, Version 2.0 | FOSS, build only |
| `org.jetbrains:annotations:23.0.0` | github transitive, foss transitive, play transitive, samsung transitive, unitTest transitive, instrumentation direct | The Apache Software License, Version 2.0 | FOSS |
| `org.json:json:20240303` | unitTest direct | Public Domain | Test only, replaceable |
| `org.jvnet.staxex:stax-ex:1.8.1` | buildPlugins transitive | Eclipse Distribution License - v 1.0 | FOSS, build only |
| `org.ow2.asm:asm-analysis:9.6` | buildPlugins transitive | BSD-3-Clause | FOSS, build only |
| `org.ow2.asm:asm-commons:9.6` | buildPlugins transitive | BSD-3-Clause | FOSS, build only |
| `org.ow2.asm:asm-tree:9.6` | buildPlugins transitive | BSD-3-Clause | FOSS, build only |
| `org.ow2.asm:asm-util:9.6` | buildPlugins transitive | BSD-3-Clause | FOSS, build only |
| `org.ow2.asm:asm:9.6` | buildPlugins transitive | BSD-3-Clause | FOSS, build only |
| `org.slf4j:slf4j-api:1.7.30` | buildPlugins transitive | MIT License (inherited POM) | FOSS, build only |
| `org.tensorflow:tensorflow-lite-metadata:0.1.0-rc2` | buildPlugins transitive | No license resolved from cached POM chain | Further investigation, build only |

v1.5.1 SmartScan also bundles French and Spanish under Apache 2.0 from tessdata_fast 4.1.0 commit 65727574dfcd264acbb0c3e07860e4e9e9b22185. The models add 3,424,798 uncompressed bytes and use the existing OCR engine and packaged license. [Pinned model sources](https://github.com/tesseract-ocr/tessdata_fast/tree/65727574dfcd264acbb0c3e07860e4e9e9b22185)

| Model | SHA-256 |
| --- | --- |
| French | ced037562e8c80c13122dece28dd477d399af80911a28791a66a63ac1e3445ca |
| Spanish | 6f2e04d02774a18f01bed44b1111f2cd7f3ba7ac9dc4373cd3f898a40ea6b464 |
