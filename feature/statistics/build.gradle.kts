plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            freeCompilerArgs.add("-Xexpect-actual-classes")
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    )

    applyDefaultHierarchyTemplate()

    sourceSets {
        all {
            languageSettings.optIn("kotlin.experimental.ExperimentalObjCName")
        }

        val commonMain = getByName("commonMain") {
            dependencies {
                implementation(project(":core:domain"))
                implementation(project(":core:designsystem"))
                implementation(project(":core:ui"))

                implementation(libs.compose.foundation)
                implementation(libs.compose.ui)
                implementation(libs.compose.ui.graphics)
                implementation(compose.material3)
                implementation(compose.animation)
                implementation(libs.kotlinx.coroutines.core)
            }
        }

        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
            }
        }

        getByName("androidMain") {
            dependencies {
                implementation(project(":core:data"))
                implementation(project(":core:backdrop"))

                // Android Core
                implementation(libs.androidx.core.ktx)
                implementation(libs.androidx.lifecycle.runtime.ktx)
                implementation(libs.androidx.lifecycle.viewmodel.compose)
                implementation(libs.androidx.activity.compose)

                // Android Compose / M3
                implementation(libs.androidx.compose.ui.tooling.preview)
                implementation(libs.androidx.compose.material3)
                implementation(libs.androidx.compose.material.icons.extended)

                // Navigation
                implementation(libs.androidx.navigation.compose)

                // Hilt
                implementation(libs.hilt.android)
                implementation(libs.hilt.navigation.compose)

                // Charts - Vico
                implementation("com.patrykandpatrick.vico:compose:2.0.0-alpha.28")
                implementation("com.patrykandpatrick.vico:core:2.0.0-alpha.28")
                implementation("com.patrykandpatrick.vico:compose-m3:2.0.0-alpha.28")
            }
        }

        getByName("androidUnitTest") {
            dependencies {
                implementation(libs.junit)
            }
        }

        val skikoMain = create("skikoMain") {
            dependsOn(commonMain)
        }

        getByName("iosMain") {
            dependsOn(skikoMain)
        }
    }
}

dependencies {
    add("kspAndroid", libs.hilt.compiler)
    add("androidMainImplementation", platform(libs.androidx.compose.bom))
    add("debugImplementation", libs.androidx.compose.ui.tooling)
    add("debugImplementation", libs.androidx.compose.ui.test.manifest)
}

android {
    namespace = "com.jian.nemo.feature.statistics"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
