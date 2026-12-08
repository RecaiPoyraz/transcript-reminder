import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.0.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
    id("org.jetbrains.compose") version "1.7.3"
}

apply(from = "packaging/browser-host/build.gradle.kts")

group = "app.transcriptreminder"
version = "0.3.5-dev"

kotlin { jvmToolchain(21) }

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("net.java.dev.jna:jna-platform:5.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}

tasks.test { useJUnitPlatform() }

tasks.named<Copy>("processResources") {
    from(layout.projectDirectory.file("LICENSE"))
}

val windowsResources = layout.buildDirectory.dir("generated/desktop-resources")
if (System.getProperty("os.name").startsWith("Windows")) {
    val framework = file("${System.getenv("WINDIR")}/Microsoft.NET/Framework64/v4.0.30319")
    val source = layout.projectDirectory.file("packaging/windows/TeamsCallProbe.cs")
    val destination = windowsResources.map { it.file("windows/TeamsCallProbe.exe") }
    val compileTeamsProbe by tasks.registering(Exec::class) {
        inputs.file(source)
        outputs.file(destination)
        val binary = destination.get().asFile
        doFirst { binary.parentFile.mkdirs() }
        commandLine(
            framework.resolve("csc.exe"), "/nologo", "/codepage:65001", "/target:winexe", "/platform:x64",
            "/reference:${framework.resolve("WPF/UIAutomationClient.dll")}",
            "/reference:${framework.resolve("WPF/UIAutomationTypes.dll")}",
            "/reference:${framework.resolve("WPF/WindowsBase.dll")}",
            "/out:$binary", source.asFile,
        )
    }
    tasks.matching { it.name == "prepareAppResources" }.configureEach { dependsOn(compileTeamsProbe) }
}

compose.desktop {
    application {
        mainClass = "app.transcriptreminder.AppKt"
        jvmArgs += listOf("-Dfile.encoding=UTF-8", "-DtranscriptReminder.version=${project.version}")
        buildTypes.release.proguard {
            // The ProGuard version bundled with Compose 1.7.3 cannot read Java 21 bytecode.
            isEnabled.set(false)
        }
        nativeDistributions {
            appResourcesRootDir.set(windowsResources)
            targetFormats(TargetFormat.Exe, TargetFormat.Msi, TargetFormat.Dmg)
            packageName = "Transcript Reminder"
            packageVersion = "0.3.5"
            description = "Reminds users to start meeting transcription"
            vendor = "Transcript Reminder contributors"
            copyright = "Copyright © 2026 Transcript Reminder contributors"
            windows {
                iconFile.set(project.file("src/main/resources/icons/app.ico"))
                menu = true
                shortcut = false
                perUserInstall = true
                upgradeUuid = "2f673169-4466-4bbf-a267-d5d12a66981a"
            }
            macOS {
                // Compose requires a positive major version for macOS bundle metadata.
                packageVersion = "1.0.0"
                iconFile.set(project.file("src/main/resources/icons/app.icns"))
                bundleID = "app.transcriptreminder"
                infoPlist {
                    extraKeysRawXml = "<key>LSUIElement</key><true/>"
                }
            }
        }
    }
}
