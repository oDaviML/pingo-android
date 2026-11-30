plugins {
    id("pingo.android.feature")
}

android {
    namespace = "com.pingo.feature.recurrences.impl"
}

dependencies {
    implementation(project(":feature:recurrences:api"))
    implementation(project(":core:data"))
    implementation(project(":core:ui"))
    testImplementation(project(":core:testing"))
    testImplementation(project(":core:database"))
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(project(":core:common"))
    androidTestImplementation(project(":core:data"))
    androidTestImplementation(project(":core:designsystem"))
    androidTestImplementation(project(":core:model"))
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.activity.compose)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.compose.ui.test.manifest)
}
