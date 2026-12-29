plugins {
    `kotlin-dsl`
}

dependencies {
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}

gradlePlugin {
    plugins {
        register("upstream") {
            id = "kmpphonenumber.upstream"
            implementationClass = "net.momsplate.kmpphonenumber.buildlogic.UpstreamPlugin"
        }
        register("metadata") {
            id = "kmpphonenumber.metadata"
            implementationClass = "net.momsplate.kmpphonenumber.buildlogic.MetadataPlugin"
        }
    }
}
