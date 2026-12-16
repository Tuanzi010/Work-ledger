import java.util.Properties
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.time.Instant

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val hostUserHome = System.getenv("USERPROFILE")
    ?: System.getenv("HOME")
    ?: System.getProperty("user.home")

val ledgerSigningDirectory = System.getenv("WORK_LEDGER_SIGNING_DIR")
    ?.let(::File)
    ?: File(project.rootDir.parentFile, "signing")
val ledgerSigningFile = File(ledgerSigningDirectory, "signing.properties")
val ledgerSigningProperties = Properties().apply {
    if (ledgerSigningFile.isFile) {
        ledgerSigningFile.reader(Charsets.UTF_8).use(::load)
    }
}
fun Properties.secret(name: String): String? {
    val encoded = getProperty("${name}Base64")
    if (!encoded.isNullOrBlank()) {
        return String(Base64.getDecoder().decode(encoded), Charsets.UTF_8)
    }
    return getProperty(name)
}
val ledgerKeystore = ledgerSigningProperties.getProperty("storeFile")
    ?.let(::File)
    ?.takeIf(File::isFile)
val ledgerStorePassword = ledgerSigningProperties.secret("storePassword")
val ledgerKeyAlias = ledgerSigningProperties.getProperty("keyAlias")
val ledgerKeyPassword = ledgerSigningProperties.secret("keyPassword")
    ?: ledgerStorePassword
val hasLedgerSigning = ledgerKeystore != null &&
    !ledgerStorePassword.isNullOrBlank() &&
    !ledgerKeyAlias.isNullOrBlank() &&
    !ledgerKeyPassword.isNullOrBlank()

val buildTimestampUtc = Instant.now().toString()
val buildCommitShort = runCatching {
    val process = ProcessBuilder("git", "rev-parse", "--short=8", "HEAD")
        .directory(rootDir)
        .redirectError(ProcessBuilder.Redirect.DISCARD)
        .start()
    if (!process.waitFor(2, TimeUnit.SECONDS)) {
        process.destroyForcibly()
        "source"
    } else {
        process.inputStream.bufferedReader().use { reader -> reader.readText().trim() }
            .takeIf { process.exitValue() == 0 && it.isNotBlank() }
            ?: "source"
    }
}.getOrDefault("source")

android {
    namespace = "com.workledger.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.workledger.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 72
        versionName = "1.2.9"
        buildConfigField("String", "BUILD_TIMESTAMP_UTC", "\"$buildTimestampUtc\"")
        buildConfigField("String", "BUILD_COMMIT_SHORT", "\"$buildCommitShort\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasLedgerSigning) {
            create("ledger") {
                storeFile = ledgerKeystore
                storePassword = ledgerStorePassword
                keyAlias = ledgerKeyAlias
                keyPassword = ledgerKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfigs.findByName("ledger")?.let {
                signingConfig = it
            }
        }
        release {
            isMinifyEnabled = false
            signingConfigs.findByName("ledger")?.let {
                signingConfig = it
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // Robolectric otherwise creates its download lock beside the
                // current user home. Keep both the lock and Maven lookup in a
                // writable, existing user home on Windows.
                // sqlite4java on Windows cannot open databases whose path
                // exceeds the legacy MAX_PATH limit. Robolectric adds a long
                // sandbox suffix, so keep its temp root outside the project.
                val testTmpRoot = file(
                    System.getenv("TEMP")
                        ?: System.getenv("TMP")
                        ?: System.getProperty("java.io.tmpdir"),
                )
                val testTmp = testTmpRoot.resolve("work-ledger-robolectric")
                val testHome = layout.buildDirectory.dir("robolectric-home")
                    .get()
                    .asFile
                testTmp.mkdirs()
                testHome.mkdirs()
                it.systemProperty("java.io.tmpdir", testTmp.absolutePath)
                it.systemProperty("user.home", testHome.absolutePath)
                val robolectricDependencyDir = rootProject.file("../toolchain/robolectric")
                if (robolectricDependencyDir.isDirectory) {
                    it.systemProperty("robolectric.offline", "true")
                    it.systemProperty(
                        "robolectric.dependency.dir",
                        robolectricDependencyDir.absolutePath,
                    )
                }
                val mavenRepository = file(hostUserHome).resolve(".m2/repository")
                if (mavenRepository.isDirectory) {
                    it.systemProperty("maven.repo.local", mavenRepository.absolutePath)
                }
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")

    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Experimental settings preview. Miuix is used only in the opt-in
    // experiment screen; the rest of the app keeps the existing visual system.
    implementation("top.yukonga.miuix.kmp:miuix:0.2.9")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

