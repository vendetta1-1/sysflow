plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.detekt)
    id("com.sysflow.publishing")
}

android {
    namespace = "com.sysflow.sysflow"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar()
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    api(libs.coroutines.core)
    implementation(libs.coroutines.android)
    detektPlugins(libs.detekt.formatting)
    testImplementation(libs.bundles.tests)
    androidTestImplementation(libs.bundles.tests.android)
}
