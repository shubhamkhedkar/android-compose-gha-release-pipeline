plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.lint) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kover)
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "io.gitlab.arturbosch.detekt")

    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set(rootProject.libs.versions.ktlint.cli)
        android.set(true)
        ignoreFailures.set(false)
        reporters {
            reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.PLAIN)
            reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.SARIF)
        }
    }

    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        buildUponDefaultConfig = true
        allRules = false
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        parallel = true
    }
}

dependencies {
    kover(project(":core"))
    kover(project(":app"))
}

kover {
    reports {
        filters {
            excludes {
                // Compose UI glue is exercised on device, not in JVM unit tests.
                classes(
                    "dev.shubhamkhedkar.rentwise.MainActivity*",
                    "dev.shubhamkhedkar.rentwise.ui.*",
                    "*ComposableSingletons*",
                    "*.BuildConfig",
                )
            }
        }
        verify {
            rule("Line coverage of domain + view-model code") {
                minBound(90)
            }
        }
    }
}
