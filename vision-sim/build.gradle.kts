// Real pictures for student code: OpenCV, EasyOpenCV and a program's own VisionProcessor. Only for the app; the website has no camera.
// Its classes stand in front of the ftc-sim ones with the same names, so it has to come first on a class path.
plugins { `java-library` }

val everything: Configuration by configurations.creating { isTransitive = false }
dependencies { everything("org.openpnp:opencv:4.9.0-0") }

/** OpenCV's Java classes, and its library for 64 bit Windows. The download has them for every system, and is 110 MB. */
val openCvClasses by tasks.registering(Jar::class) {
    archiveFileName = "opencv.jar"
    destinationDirectory = layout.buildDirectory.dir("opencv")
    from({ zipTree(everything.singleFile) }) { include("org/opencv/**", "META-INF/LICENSE*") }
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}
val openCvLibrary by tasks.registering(Sync::class) {
    from({ zipTree(everything.singleFile) }) { include("nu/pattern/opencv/windows/x86_64/*.dll"); eachFile { path = name }; includeEmptyDirs = false }
    into(layout.buildDirectory.dir("opencv-library"))
}
dependencies {
    api(files(openCvClasses))
    api(project(":ftc-sim"))
    api(project(":game"))
}
