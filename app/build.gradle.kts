plugins {
    id("indigo.android.application")
    id("indigo.android.compose")
    id("indigo.android.hilt")
}

fun signingValue(property: String, environment: String): String? =
    providers
        .gradleProperty("indigo.signing.$property")
        .orElse(providers.environmentVariable("INDIGO_SIGNING_$environment"))
        .orNull
        ?.takeIf { it.isNotBlank() }

android {
    val keyStorePath = signingValue("storeFile", "STORE_FILE")
    val storePass = signingValue("storePassword", "STORE_PASSWORD")
    val alias = signingValue("keyAlias", "KEY_ALIAS")
    val keyPass = signingValue("keyPassword", "KEY_PASSWORD")
    val releaseSigning =
        if (keyStorePath != null && storePass != null && alias != null && keyPass != null) {
            signingConfigs.create("release") {
                storeFile = rootProject.file(keyStorePath)
                storePassword = storePass
                keyAlias = alias
                keyPassword = keyPass
            }
        } else null

    buildTypes {
        release {
            signingConfig = releaseSigning
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":components"))
    implementation(project(":feature:root"))
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.core.splashscreen)
}
