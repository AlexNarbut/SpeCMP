import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    id("specmp.kmp.library")
}

kotlin {
    (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
        optimization {
            consumerKeepRules.publish = true
            consumerKeepRules.files.add(file("consumer-rules.pro"))
        }
    }

    // Нейросетевой голос — общий код Android и desktop (ресурсы голоса); вызовы sherpa-onnx — по платформам: у AAR
    // Kotlin API, у JVM-артефакта Java API (один пакет, разные классы).
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("jvmAndAndroid") {
                withJvm()
                withCompilations { it.platformType == KotlinPlatformType.androidJvm }
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(project(":core:voice"))
            implementation(project(":core:localization"))
            implementation(project(":core:lifecycle"))
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kermit)
            implementation(libs.koin.core)
        }

        androidMain.dependencies {
            implementation(libs.sherpa.onnx.android)
        }
        jvmMain.dependencies {
            implementation(libs.sherpa.onnx.jvm)
            // Все ОС в каждом desktop-пакете: нужную библиотеку sherpa выбирает при загрузке (os.name/os.arch).
            implementation(libs.sherpa.onnx.jvm.native.osx.aarch64)
            implementation(libs.sherpa.onnx.jvm.native.osx.x64)
            implementation(libs.sherpa.onnx.jvm.native.win.x64)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
