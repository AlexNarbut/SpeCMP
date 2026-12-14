plugins {
    id("specmp.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":feature:account"))
            api(project(":core:common"))
            api(libs.kotlinx.coroutines.core)
        }
    }
}
