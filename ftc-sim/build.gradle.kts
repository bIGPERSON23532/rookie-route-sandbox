// The fake FTC library. Plain Java 8 with no dependencies, because the Rookie Route website uses a copy of this folder.
plugins { java }

sourceSets {
    main { java.setSrcDirs(listOf("src")) }
    test { java.setSrcDirs(listOf("test")) }
}
tasks.withType<JavaCompile>().configureEach {
    options.release = 8
    options.compilerArgs.add("-Xlint:-options")
}
val libraryTest by tasks.registering(JavaExec::class) {
    description = "Runs the library's own tests, which need no test framework."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "ftcsim.LibraryTest"
}
tasks.named<Test>("test") { enabled = false }
tasks.named("check") { dependsOn(libraryTest) }
