// Libraries that teams add to their own projects: Pedro Pathing, unchanged except for its clock, and FTC Dashboard's names, written for
// the simulator. Student code sees them as if they were in its build.dependencies.gradle.
plugins { `java-library` }

dependencies { api(project(":ftc-sim")) }

/** Pedro counts robot time here, and shows its path on the field. Stops the build if a new version doesn't have these places. */
val changes = mapOf(
    "controllers/Controller" to listOf("System.nanoTime()" to "rookieroute.libs.Clock.nanoTime()"),
    "controllers/PIDController" to listOf("System.nanoTime()" to "rookieroute.libs.Clock.nanoTime()"),
    "localization/FusionLocalizer" to listOf("System.nanoTime()" to "rookieroute.libs.Clock.nanoTime()"),
    "utils/Timer" to listOf("System.nanoTime()" to "rookieroute.libs.Clock.nanoTime()"),
    "follower/Follower" to listOf("System.nanoTime()" to "rookieroute.libs.Clock.nanoTime()", "logger.accept(debug());\n        }\n" to "logger.accept(debug());\n        }\n        com.pedropathing.SimView.update(this);\n"),
    "revhub/localizers/PinpointLocalizer" to listOf("Thread.sleep(" to "rookieroute.libs.Clock.sleep("),
)
val pedroForSimulator by tasks.registering(Copy::class) {
    val to = layout.buildDirectory.dir("pedro-src")
    from("pedro/src")
    into(to)
    inputs.property("changes", changes.toString())
    doLast {
        for ((name, pairs) in changes) {
            val file = to.get().file("com/pedropathing/$name.java").asFile
            var text = file.readText().replace("\r\n", "\n")
            for ((old, new) in pairs) { require(old in text) { "$name doesn't have: $old" }; text = text.replace(old, new) }
            file.writeText(text)
        }
    }
}
sourceSets { main { java.setSrcDirs(listOf("dashboard/src", "shim", pedroForSimulator)) } }
tasks.withType<JavaCompile>().configureEach {
    options.release = 8
    options.compilerArgs.addAll(listOf("-Xlint:-options", "-nowarn", "-g"))
}
tasks.jar { from("pedro") { include("LICENSE*", "NOTICE*"); into("META-INF/pedro") } }
