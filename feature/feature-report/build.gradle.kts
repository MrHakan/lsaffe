plugins {
    alias(libs.plugins.deckwatch.android.feature)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.deckwatch.feature.report"
}

dependencies {
    // §13.3 Due-list scope consumes DueExportRequest straight from the Due tab.
    implementation(project(":feature:feature-inspection"))

    // The flag, class and vessel type names, so a report says what the vessel form says.
    implementation(project(":feature:feature-vessel"))

    // §13.6 "Save to Downloads" via the Storage Access Framework.
    implementation(libs.androidx.documentfile)

    implementation(libs.androidx.compose.material.icons.extended)
}
