plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.jetbrains.compose)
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
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "SharedApp"
            isStatic = true
            export(project(":core:common"))
            export(project(":core:designsystem"))
            export(project(":core:domain"))
            export(project(":core:ui"))
        }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        all {
            languageSettings.optIn("kotlin.experimental.ExperimentalObjCName")
        }

        val commonMain = getByName("commonMain") {
            dependencies {
                api(project(":core:common"))
                api(project(":core:designsystem"))
                api(project(":core:domain"))
                api(project(":core:ui"))

                implementation(project(":core:backdrop"))
                implementation(project(":core:data"))

                implementation(project(":feature:settings"))
                implementation(project(":feature:statistics"))
                implementation(project(":feature:collection"))
                implementation(project(":feature:user"))
                implementation(project(":feature:test"))
                implementation(project(":feature:library"))
                implementation(project(":feature:learning"))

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
                implementation(libs.androidx.core.ktx)
                implementation(libs.androidx.activity.compose)
            }
        }

        val skikoMain = create("skikoMain") {
            dependsOn(commonMain)
        }

        getByName("iosMain") {
            dependsOn(skikoMain)
            dependencies {
            }
        }
    }
}

android {
    namespace = "com.jian.nemo.shared"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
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
