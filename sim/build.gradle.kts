// The field, the robot, its clock, and compiling and running student code. No window code here.
plugins { `java-library` }

dependencies {
    api(project(":vision-sim")) // before ftc-sim, see there
    api(project(":ftc-sim"))
    api(project(":game"))
    api(project(":team-libs"))
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.test {
    maxParallelForks = 2 // the test classes don't share anything
    val library = project(":vision-sim").layout.buildDirectory.file("opencv-library/opencv_java490.dll")
    dependsOn(":vision-sim:openCvLibrary")
    systemProperty("rookieroute.opencv", library.get().asFile.path)
}
