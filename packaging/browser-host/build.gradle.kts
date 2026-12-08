// Chrome and Edge launch this helper directly over stdin/stdout.
val system = System.getProperty("os.name")
val windows = system.startsWith("Windows")
if (windows || system.startsWith("Mac")) {
    val platform = if (windows) "windows" else "macos"
    val executable = if (windows) "TranscriptReminderBrowserHost.exe" else "TranscriptReminderBrowserHost"
    val source = rootProject.file("packaging/browser-host")
    val binaryDir = layout.buildDirectory.dir("browser-host-cmake").get().asFile
    val resources = layout.buildDirectory.dir("generated/desktop-resources/$platform").get().asFile
    val configure = tasks.register<Exec>("configureBrowserHost") {
        inputs.file(source.resolve("CMakeLists.txt"))
        outputs.file(binaryDir.resolve("CMakeCache.txt"))
        commandLine("cmake", "-S", source, "-B", binaryDir, "-DCMAKE_BUILD_TYPE=Release",
            "-DCMAKE_RUNTIME_OUTPUT_DIRECTORY=$resources", "-DCMAKE_RUNTIME_OUTPUT_DIRECTORY_RELEASE=$resources")
        if (windows) args("-A", "x64")
    }
    val compile = tasks.register<Exec>("compileBrowserHost") {
        dependsOn(configure)
        inputs.files(source.resolve("host.c"), source.resolve("CMakeLists.txt"))
        outputs.file(resources.resolve(executable))
        commandLine("cmake", "--build", binaryDir, "--config", "Release")
    }
    tasks.matching { it.name == "prepareAppResources" }.configureEach { dependsOn(compile) }
}

// Compose copies resources via File.copyTo(), which can clear the POSIX execute bit.
if (system.startsWith("Mac")) {
    tasks.matching { it.name == "createDistributable" || it.name == "createReleaseDistributable" }.configureEach {
        val variant = if (name == "createReleaseDistributable") "main-release" else "main"
        val bundle = layout.buildDirectory.dir("compose/binaries/$variant/app/Transcript Reminder.app").get().asFile
        doLast {
            val host = bundle.walkTopDown().single { it.isFile && it.name == "TranscriptReminderBrowserHost" }
            check(host.setExecutable(true, false)) { "Could not set execute permission for the Chrome/Edge host" }
        }
    }
}
