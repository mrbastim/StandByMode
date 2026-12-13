import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedArtifactResult
import org.gradle.maven.MavenModule
import org.gradle.maven.MavenPomArtifact
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.mrbastim.standbymode"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mrbastim.standbymode"
        minSdk = 28
        targetSdk = 35
        versionCode = providers.gradleProperty("standbyVersionCode").get().toInt()
        versionName = providers.gradleProperty("standbyVersionName").get()
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    val releaseKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
    val releaseSigningConfig = if (releaseKeystorePath.isNullOrBlank()) {
        null
    } else {
        signingConfigs.create("release") {
            storeFile = file(releaseKeystorePath)
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("ANDROID_KEY_ALIAS")
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
        }
    }

    buildTypes {
        getByName("debug") {
            when (providers.gradleProperty("standbyIsolatedDebug").orNull) {
                "true" -> applicationIdSuffix = ".uitest"
                "verify" -> applicationIdSuffix = ".uitest.verify"
            }
        }
        getByName("release") {
            if (releaseSigningConfig != null) {
                signingConfig = releaseSigningConfig
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Generate from each variant's resolved runtime graph, not a hand-maintained library list.
android.applicationVariants.all {
    val variantName = name
    val runtime = configurations.getByName("${variantName}RuntimeClasspath")
    val output = layout.buildDirectory.dir("generated/licenseAssets/$variantName")
    val generate = tasks.register("generate${variantName.replaceFirstChar { it.uppercase() }}LicenseAssets") {
        inputs.files(runtime)
        inputs.property("components", provider {
            runtime.incoming.resolutionResult.allComponents.map { it.id.displayName }.sorted()
        })
        inputs.file(rootProject.file("LICENSE"))
        inputs.dir("license-texts")
        outputs.dir(output)
        doLast {
            val directory = output.get().asFile.resolve("licenses").apply { mkdirs() }
            rootProject.file("LICENSE").copyTo(directory.resolve("MIT.txt"), overwrite = true)
            val components = runtime.incoming.resolutionResult.allComponents.mapNotNull {
                it.id as? ModuleComponentIdentifier
            }.sortedBy { it.displayName }
            val poms = dependencies.createArtifactResolutionQuery()
                .forComponents(components).withArtifacts(MavenModule::class.java, MavenPomArtifact::class.java)
                .execute().resolvedComponents.associate { component ->
                    component.id to (component.getArtifacts(MavenPomArtifact::class.java)
                        .filterIsInstance<ResolvedArtifactResult>().singleOrNull()?.file
                        ?: error("Missing published POM for ${component.id}: ${component.getArtifacts(MavenPomArtifact::class.java)}"))
                }
            val factory = DocumentBuilderFactory.newInstance().apply {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }
            val report = StringBuilder("Resolved runtime dependencies ($variantName)\n\n")
            components.forEach { component ->
                val pom = requireNotNull(poms[component]) { "Missing POM: $component" }
                val document = factory.newDocumentBuilder().parse(pom)
                report.append("\n=== ${component.displayName} ===\n")
                val licenses = document.getElementsByTagName("license")
                if (licenses.length == 0) {
                    // Guava's listenablefuture POM inherits its license from guava-parent.
                    check(component.displayName == "com.google.guava:listenablefuture:1.0") {
                        "No license metadata for $component; review before shipping"
                    }
                    report.append("Apache License 2.0 (guava-parent:26.0-android)\n")
                    report.append("https://repo.maven.apache.org/maven2/com/google/guava/guava-parent/26.0-android/guava-parent-26.0-android.pom\n")
                } else {
                    repeat(licenses.length) { index ->
                        val text = licenses.item(index).textContent.trim()
                        check(text.contains("apache.org/licenses/LICENSE-2.0", ignoreCase = true)) {
                            "New license for $component: bundle its full text before shipping"
                        }
                        report.append(text).append('\n')
                    }
                }
            }
            // Preserve notices from published archives, including classes.jar and libs/*.jar in AARs.
            var noticeCount = 0
            fun collect(bytes: ByteArray, origin: String) {
                ZipInputStream(bytes.inputStream()).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (entry.isDirectory) continue
                        val basename = entry.name.substringAfterLast('/').lowercase()
                        if (listOf("license", "notice", "copying", "copyright").any { basename.startsWith(it) }) {
                            noticeCount++
                            report.append("\n--- $origin!/${entry.name} ---\n")
                            report.append(zip.readBytes().toString(Charsets.UTF_8)).append('\n')
                        } else if (entry.name.endsWith(".jar")) {
                            collect(zip.readBytes(), "$origin!/${entry.name}")
                        }
                    }
                }
            }
            runtime.resolvedConfiguration.resolvedArtifacts.sortedBy { it.moduleVersion.id.toString() }.forEach {
                collect(it.file.readBytes(), "${it.moduleVersion.id}/${it.file.name}")
            }
            report.append("\nArchive license/notice files found: $noticeCount\n")
            report.append("\n=== Apache License 2.0 ===\n")
                .append(file("license-texts/Apache-2.0.txt").readText())
            directory.resolve("THIRD_PARTY.txt").writeText(report.toString())
        }
    }
    android.sourceSets.maybeCreate(variantName).assets.srcDir(generate)
    tasks.named("merge${variantName.replaceFirstChar { it.uppercase() }}Assets").configure { dependsOn(generate) }
    tasks.configureEach {
        if (name.contains(variantName, ignoreCase = true) && name.contains("lint", ignoreCase = true)) {
            dependsOn(generate)
        }
    }
}
