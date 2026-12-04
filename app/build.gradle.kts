plugins {
    alias(libs.plugins.android.application)
    id("com.google.devtools.ksp")
    id("com.google.gms.google-services")
}
    android {
        namespace = "com.example.zonajuegos"
        compileSdk {
            version = release(37)
        }

        defaultConfig {
            applicationId = "com.example.zonajuegos"
            minSdk = 24
            targetSdk = 37
            versionCode = 1
            versionName = "1.0"

            testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }

        buildTypes {
            release {
                optimization {
                    enable = false
                }
            }
        }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_11
            targetCompatibility = JavaVersion.VERSION_11
        }
        buildFeatures {
            buildConfig = true
            viewBinding = true
        }
    }

// Mantiene el bytecode Kotlin en el mismo nivel que Javac (Java 11).
    kotlin {
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
        }
    }

    dependencies {
        implementation(libs.androidx.appcompat)
        implementation(libs.androidx.core.ktx)
        implementation(libs.androidx.lifecycle.runtime.ktx)
        implementation(libs.androidx.lifecycle.viewmodel.ktx)
        implementation(libs.androidx.recyclerview)
        implementation(libs.retrofit)
        implementation(libs.retrofit.gson)
        implementation(libs.glide)
        implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
        implementation("com.google.firebase:firebase-auth")
        implementation("com.google.firebase:firebase-firestore")
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.0")
        testImplementation(libs.junit)
        testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0")
        testImplementation("org.mockito:mockito-core:5.11.0")
        testImplementation("org.mockito.kotlin:mockito-kotlin:5.2.1")
        androidTestImplementation(libs.androidx.espresso.core)
        androidTestImplementation(libs.androidx.junit)

        implementation("androidx.room:room-runtime:2.8.5")
        implementation("androidx.room:room-ktx:2.8.5")

        ksp("androidx.room:room-compiler:2.8.5")


    }