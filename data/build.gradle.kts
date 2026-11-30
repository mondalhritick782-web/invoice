import java.util.Properties

plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.businesspilot.data"
    compileSdk = 37

    defaultConfig {
        minSdk = 26

        val localProperties = Properties()
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            localPropertiesFile.inputStream().use { inputStream ->
                localProperties.load(inputStream)
            }
        }
        val supabaseUrl = localProperties.getProperty("SUPABASE_URL") ?: "https://cjfxotqkpenbfwieuqri.supabase.co"
        val supabaseKey = localProperties.getProperty("SUPABASE_PUBLISHABLE_KEY") ?: "sb_publishable_QnyfKcEc_ZIQqQC92Yz-Jw_cxAXQXuV"

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"$supabaseKey\"")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(project(":domain"))

    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation("io.ktor:ktor-client-okhttp:3.0.1")

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    annotationProcessor(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
