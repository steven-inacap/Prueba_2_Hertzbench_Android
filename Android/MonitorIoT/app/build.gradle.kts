plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "cl.inacap.monitoriot"
    compileSdk = 35
    defaultConfig { applicationId = "cl.inacap.monitoriot"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "1.0" }
}
