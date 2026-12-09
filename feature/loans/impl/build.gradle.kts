plugins {
    id("pingo.android.feature")
}

android {
    namespace = "com.pingo.feature.loans.impl"
}

dependencies {
    implementation(project(":feature:loans:api"))
    implementation(project(":core:data"))
    implementation(project(":core:ui"))
    testImplementation(project(":core:testing"))
    testImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.compose.ui.test.manifest)
}
