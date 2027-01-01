import org.gradle.process.CommandLineArgumentProvider

// The window: editor, 3D view and Driver Station.
plugins { application }

val javafx = "21.0.13"
dependencies {
    implementation(project(":sim"))
    for (module in listOf("base", "graphics", "controls")) implementation("org.openjfx:javafx-$module:$javafx:win") { isTransitive = false }
    implementation("org.fxmisc.richtext:richtextfx:0.11.8") { exclude(group = "org.openjfx") }
    // Real gamepads, read through SDL.
    implementation("com.badlogicgames.jamepad:jamepad:2.30.0.0")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// What the app needs from Java itself. Some JDKs contain their own older JavaFX, and leaving it out of this list
// makes Java use ours, both here and in the packaged app.
val javaModules = listOf("java.base", "java.desktop", "java.logging", "java.xml", "java.scripting", "jdk.unsupported", "jdk.compiler", "jdk.zipfs", "jdk.jdi", "jdk.jdwp.agent", "java.management", "jdk.management")
val hideOldJavaFx = "--limit-modules=" + javaModules.joinToString(",")

// For weak laptops: less work spent compiling the app itself and collecting garbage. On two processor threads this
// took the speed test from 86% of frames to 100%.
val lightJava = listOf("-XX:TieredStopAtLevel=1", "-XX:+UseSerialGC")

// Real OpenCV, for the camera. The packaged app has it beside its jars.
val openCv = project(":vision-sim").layout.buildDirectory.file("opencv-library/opencv_java490.dll")

application {
    mainClass = "rookieroute.app.Main"
    applicationDefaultJvmArgs = listOf(hideOldJavaFx) + lightJava
}
tasks.withType<JavaCompile>().configureEach { options.compilerArgs.add(hideOldJavaFx) }
tasks.withType<Test>().configureEach { maxParallelForks = 3; setForkEvery(1); dependsOn(":vision-sim:openCvLibrary"); systemProperty("rookieroute.opencv", openCv.get().asFile.path); jvmArgs("--limit-modules=" + (javaModules + listOf("java.instrument")).joinToString(",")) }

tasks.named<JavaExec>("run") { dependsOn(":vision-sim:openCvLibrary"); systemProperty("rookieroute.opencv", openCv.get().asFile.path) }

tasks.register<JavaExec>("screenshots") {
    dependsOn(":vision-sim:openCvLibrary")
    systemProperty("rookieroute.opencv", openCv.get().asFile.path)
    description = "Saves pictures of the window to app/build/screenshots."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "rookieroute.app.Screenshots"
    jvmArgs(lightJava + hideOldJavaFx)
    args(layout.buildDirectory.dir("screenshots").get().asFile.path)
    if (project.hasProperty("launcher")) args("launcher") // only the launcher robot
    if (project.hasProperty("suite")) args("suite") // the BIOBUZZ field and every workspace
    if (project.hasProperty("camera")) args("camera") // only the camera and the tags
    if (project.hasProperty("sharing")) args("sharing") // only the suggestions and the warning
}

// ---- The download: a folder with its own small Java, zipped. Nothing to install. ----

val appName = "Rookie Route Sandbox"
val javaHome: File = File(System.getProperty("java.home"))
val packageDir = layout.buildDirectory.dir("package")
version = "0.2.0"

val appJars = tasks.register<Sync>("appJars") {
    dependsOn(":vision-sim:openCvLibrary")
    from(tasks.jar, configurations.runtimeClasspath, openCv)
    into(packageDir.map { it.dir("jars") })
}
val smallJava = tasks.register<Exec>("smallJava") {
    val out = packageDir.map { it.dir("java") }
    outputs.dir(out)
    inputs.property("modules", javaModules)
    doFirst { delete(out) }
    // Keeps bin/java.exe (no --strip-native-commands), because student code runs in a Java process of its own.
    commandLine(File(javaHome, "bin/jlink").path, "--add-modules", javaModules.joinToString(","), "--strip-debug", "--no-header-files", "--no-man-pages", "--compress=2", "--output", out.get().asFile.path)
}
val appFolder = tasks.register<Exec>("appFolder") {
    val out = packageDir.map { it.dir("app") }
    val speedTest = rootProject.file("packaging/speed-test.properties")
    val checkAutos = rootProject.file("packaging/check-autos.properties")
    val icon = rootProject.file("packaging/icon.ico")
    inputs.files(appJars, smallJava, speedTest, checkAutos, icon)
    outputs.dir(out)
    doFirst { delete(out) }
    commandLine(File(javaHome, "bin/jpackage").path, "--type", "app-image", "--name", appName, "--app-version", version.toString(), "--vendor", appName, "--icon", icon.path,
        "--input", packageDir.get().dir("jars").asFile.path, "--main-jar", tasks.jar.get().archiveFileName.get(), "--main-class", "rookieroute.app.Main", "--runtime-image", packageDir.get().dir("java").asFile.path,
        *lightJava.flatMap { listOf("--java-options", it) }.toTypedArray(),
        "--add-launcher", "Speed test=${speedTest.path}", "--add-launcher", "Check autos=${checkAutos.path}", "--dest", out.get().asFile.path)
}
tasks.register<Zip>("download") {
    description = "Makes the zip people download: app/build/distributions."
    from(appFolder)
    from(rootProject.files("LICENSE", "THIRD-PARTY-NOTICES.txt")) { into(appName) }
    archiveFileName = "rookie-route-sandbox-$version-windows.zip"
    destinationDirectory = layout.buildDirectory.dir("distributions")
}
