// The field, the robot, its clock, and compiling and running student code. No window code here.
plugins { `java-library` }

dependencies {
    api(project(":ftc-sim"))
    implementation("org.ode4j:core:0.5.4")
    runtimeOnly("org.slf4j:slf4j-nop:2.0.7") // the physics library logs through this
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.test { maxParallelForks = 2 } // the two test classes don't share anything
