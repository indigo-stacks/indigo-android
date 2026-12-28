plugins { id("indigo.android.feature") }

dependencies {
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.compose.test.junit4)
}
