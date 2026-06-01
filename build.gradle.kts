plugins {
    id("com.android.application") version "8.8.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}

data class OfflinePrivacyFinding(
    val category: String,
    val file: String,
    val line: Int?,
    val reason: String
)

val forbiddenManifestPermissions = listOf(
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.ACCESS_WIFI_STATE",
    "android.permission.CHANGE_NETWORK_STATE",
    "android.permission.MANAGE_EXTERNAL_STORAGE",
    "android.permission.READ_EXTERNAL_STORAGE",
    "android.permission.WRITE_EXTERNAL_STORAGE"
)

val forbiddenRemoteAndTrackingTerms = listOf(
    "google-analytics",
    "firebase",
    "crashlytics",
    "sentry",
    "amplitude",
    "admob",
    "doubleclick",
    "googletagmanager",
    "facebook.net",
    "mixpanel"
)

val forbiddenDependencyTerms = listOf(
    "firebase",
    "google-analytics",
    "play-services-analytics",
    "crashlytics",
    "admob",
    "play-services-ads",
    "sentry",
    "remote-config",
    "advertising",
    "doubleclick",
    "googletagmanager",
    "facebook.net",
    "mixpanel",
    "amplitude",
    "segment"
)

fun File.relativeToRoot(): String = relativeTo(rootDir).path.replace(File.separatorChar, '/')

fun scanTextFile(
    file: File,
    category: String,
    predicate: (line: String) -> String?
): List<OfflinePrivacyFinding> {
    if (!file.isFile) return emptyList()

    return file.readLines().mapIndexedNotNull { index, line ->
        predicate(line)?.let { reason ->
            OfflinePrivacyFinding(category, file.relativeToRoot(), index + 1, reason)
        }
    }
}

fun isForbiddenTrackingReference(line: String): String? {
    val lower = line.lowercase()
    val directMatch = forbiddenRemoteAndTrackingTerms.firstOrNull { lower.contains(it) }
    if (directMatch != null) {
        return directMatch
    }

    // "segment" is common geometry/parser vocabulary. Match only likely Segment analytics identifiers.
    val segmentIndicators = listOf(
        "segment.com",
        "segment.io",
        "analytics.segment",
        "@segment",
        "com.segment",
        "segment-analytics",
        "segmentanalytics"
    )
    return segmentIndicators.firstOrNull { lower.contains(it) }?.let { "segment" }
}

fun isAllowedLocalOrNonRuntimeUrl(file: File, line: String): Boolean {
    val trimmed = line.trim()
    return trimmed.contains("appassets.androidplatform.net") ||
        trimmed.contains("\$LocalAssetHost") ||
        trimmed.contains("http://schemas.android.com/apk/res/android") ||
        trimmed.contains("http://www.w3.org/") ||
        trimmed.contains("xmlns=") ||
        trimmed.contains("xmlns:xlink=") ||
        trimmed.contains("Licensed under MIT") ||
        trimmed.contains("101arrowz.github.io/fflate") ||
        (
            file.relativeToRoot() == "app/src/main/assets/viewer/o3dv.min.js" &&
                listOf(
                    "chevrotain.io/docs/",
                    "github.com/chevrotain/chevrotain/",
                    "github.com/bd82/regexp-to-ast/issues",
                    "en.wikipedia.org/wiki/LL_parser",
                    "unpkg.com/chevrotain"
                ).any { trimmed.contains(it) }
            )
}

fun sourceAndAssetFiles(): List<File> {
    val roots = listOf(file("app/src"))

    val extensions = setOf(
        "xml",
        "kt",
        "kts",
        "java",
        "js",
        "css",
        "html",
        "json",
        "svg",
        "properties",
        "toml"
    )

    return roots.flatMap { root ->
        when {
            root.isFile -> listOf(root)
            root.isDirectory -> root.walkTopDown()
                .filter { it.isFile && it.extension.lowercase() in extensions }
                .toList()
            else -> emptyList()
        }
    }.distinct()
}

fun gradleDefinitionFiles(): List<File> {
    val files = mutableListOf<File>()
    files += listOf(
        file("build.gradle.kts"),
        file("settings.gradle.kts"),
        file("app/build.gradle.kts"),
        file("gradle.properties")
    ).filter { it.isFile }

    val gradleDir = file("gradle")
    if (gradleDir.isDirectory) {
        files += gradleDir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in setOf("toml", "properties", "gradle", "kts") }
            .toList()
    }
    return files.distinct()
}

tasks.register("verifyOfflinePrivacy") {
    group = "verification"
    description = "Verifies the Android MVP has no network permissions, remote runtime references, or tracking SDK dependencies."

    dependsOn(":app:processDebugMainManifest")

    doLast {
        val findings = mutableListOf<OfflinePrivacyFinding>()

        val manifestFiles = mutableListOf(file("app/src/main/AndroidManifest.xml"))
        val mergedManifestRoot = file("app/build/intermediates/merged_manifest")
        if (mergedManifestRoot.isDirectory) {
            manifestFiles += mergedManifestRoot.walkTopDown()
                .filter { it.isFile && it.name == "AndroidManifest.xml" }
                .toList()
        }

        manifestFiles.distinct().forEach { manifest ->
            findings += scanTextFile(manifest, "Manifest permission") { line ->
                forbiddenManifestPermissions.firstOrNull { line.contains(it) }
                    ?.let { "Forbidden permission declared: $it" }
            }
        }

        sourceAndAssetFiles().forEach { sourceFile ->
            findings += scanTextFile(sourceFile, "Remote/tracking reference") { line ->
                val trackingTerm = isForbiddenTrackingReference(line)
                when {
                    trackingTerm != null -> "Forbidden tracking or remote SDK reference: $trackingTerm"
                    Regex("""https?://""").containsMatchIn(line) && !isAllowedLocalOrNonRuntimeUrl(sourceFile, line) ->
                        "Forbidden remote URL reference. Only the local WebViewAssetLoader origin is allowed at runtime."
                    else -> null
                }
            }
        }

        gradleDefinitionFiles().forEach { gradleFile ->
            findings += scanTextFile(gradleFile, "Dependency") { line ->
                val lower = line.lowercase()
                val isDependencyDeclaration = listOf(
                    "implementation(",
                    "api(",
                    "compileonly(",
                    "runtimeonly(",
                    "debugimplementation(",
                    "releaseimplementation(",
                    "id("
                ).any { lower.contains(it) }

                if (!isDependencyDeclaration) {
                    null
                } else {
                    forbiddenDependencyTerms.firstOrNull { lower.contains(it) }
                        ?.let { "Forbidden analytics, tracking, ads, crash, or remote config dependency term: $it" }
                }
            }
        }

        println()
        println("Offline privacy verification report")
        println("-----------------------------------")

        if (findings.isEmpty()) {
            println("PASS")
            println("No forbidden network permissions, remote runtime URLs, tracking terms, or blocked dependency terms were found.")
            return@doLast
        }

        println("FAIL")
        findings.forEach { finding ->
            val location = if (finding.line != null) {
                "${finding.file}:${finding.line}"
            } else {
                finding.file
            }
            println("- [${finding.category}] $location - ${finding.reason}")
        }

        throw GradleException("Offline privacy verification failed with ${findings.size} finding(s).")
    }
}

gradle.projectsEvaluated {
    project(":app").tasks.matching { it.name == "assembleDebug" }.configureEach {
        dependsOn(rootProject.tasks.named("verifyOfflinePrivacy"))
    }
}
