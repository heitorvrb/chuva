import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "dev.chuva"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.heitorvrb.chuva"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "1.0.0"
    }

    // Chave de assinatura em signing/ (fora do git): release.jks e signing.properties.
    val signingDir = rootProject.file("signing")
    val signingProps = Properties().apply {
        val f = signingDir.resolve("signing.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    val keystorePath: String? = signingProps.getProperty("CHUVA_KEYSTORE")
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = signingDir.resolve(keystorePath)
                storePassword = signingProps.getProperty("CHUVA_KEYSTORE_PASSWORD")
                keyAlias = signingProps.getProperty("CHUVA_KEY_ALIAS")
                keyPassword = signingProps.getProperty("CHUVA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (keystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                logger.warn("signing/signing.properties não encontrado: o APK de release sairá sem assinatura.")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        generateLocaleConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // Prints da Play: ./gradlew testDebugUnitTest --tests '*PlayScreenshots' -PscreenshotsDir=<pasta>
                it.systemProperty("screenshots.dir", project.findProperty("screenshotsDir")?.toString() ?: "")
                // Robolectric no JDK 25 precisa acessar internals de java.base.
                it.jvmArgs(
                    "--add-exports=java.base/jdk.internal.access=ALL-UNNAMED",
                    "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
                    "--add-opens=java.base/java.io=ALL-UNNAMED",
                )
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.glance.appwidget)
    implementation(libs.work.runtime)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.coroutines.test)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
