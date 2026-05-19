import org.jlleitschuh.gradle.ktlint.KtlintExtension

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.composeHotReload) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.cyclonedx)
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kover)
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.ktor) apply false
}

subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    extensions.configure<KtlintExtension> {
        filter {
            exclude("**/generated/**")
            exclude("**/ActualResourceCollectors.kt")
        }
    }
}

tasks.register("ktlintCheckAll") {
    dependsOn(
        ":server:ktlintCheck",
        ":shared:ktlintCheck",
    )
}

tasks.register("detektAll") {
    dependsOn(
        ":composeApp:detekt",
        ":server:detekt",
        ":shared:detekt",
    )
}

tasks.register("qualityCheck") {
    dependsOn(
        "ktlintCheckAll",
        "detektAll",
        "koverXmlReport",
        "cyclonedxBom",
    )
}
