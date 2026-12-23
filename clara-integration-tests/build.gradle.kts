plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

group = "de.unistuttgart.iste.sqa.clara"

kotlin {
    jvmToolchain(21)
}

dependencies {
    testImplementation(project(":clara-app"))

    testImplementation(libs.bundles.kotest)

    testImplementation(platform(libs.grpc.bom))
    testImplementation(libs.grpc.kotlin.stub)
    testImplementation(libs.protobuf.kotlin)
    testImplementation(libs.arrow.core)
}

tasks.test {
    useJUnitPlatform()
}
