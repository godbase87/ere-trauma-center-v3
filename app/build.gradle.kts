
plugins {
    id("com.android.application")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.ere.traumacenter"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ere.traumacenter.mobile"
        minSdk = 24
        targetSdk = 34
        versionCode = 4
        versionName = "1.0.4"
        buildConfigField("String", "SUPABASE_URL", "\"https://fztipaqfedbbauluvhku.supabase.co\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"sb_publishable_LXgMCoty1LJCK5xXok_A0A_bo_q2_ix\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation(platform("com.google.firebase:firebase-bom:34.0.0"))
    implementation("com.google.firebase:firebase-messaging")
}
