// The BIOBUZZ field: its sizes, its moving parts, the match clock, scoring and rules. No window and no robot code here.
plugins { `java-library` }

dependencies {
    api("org.ode4j:core:0.5.4")
    runtimeOnly("org.slf4j:slf4j-nop:2.0.7") // the physics library logs through this
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
