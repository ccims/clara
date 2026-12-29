import com.bmuschko.gradle.docker.tasks.image.DockerBuildImage
import com.bmuschko.gradle.docker.tasks.image.DockerPushImage
import com.bmuschko.gradle.docker.tasks.image.Dockerfile
import com.expediagroup.graphql.plugin.gradle.graphql
import org.gradle.jvm.tasks.Jar
import java.text.SimpleDateFormat
import java.util.*

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.docker)
    alias(libs.plugins.protobuf)
    alias(libs.plugins.graphql)
    application
}

group = "de.unistuttgart.iste.sqa.clara"
version = file("version.txt")
    .readText()
    .trim()
    .also { specifiedVersion ->
        require(specifiedVersion.matches(Regex("""^\d+\.\d+\.\d+$"""))) {
            "The version specified in 'version.txt' must be formatted as semver, like '1.4.3'. Specified value: '$specifiedVersion'"
        }
    }

val dockerImageName = "ghcr.io/ccims/${project.name}"

val buildInformation = BuildInformation(project)

kotlin {
    jvmToolchain(21)
}

dependencies {
    // Hoplite and graphql-kotlin pull in an older kotlin-reflect, which must match the Kotlin version used for compilation.
    implementation(platform(kotlin("bom")))
    // grpc and reactor-netty depend on different Netty versions, keep all modules on the same one.
    implementation(platform(libs.netty.bom))
    // grpc-kotlin depends on an older grpc-java than the one the code is generated for.
    implementation(platform(libs.grpc.bom))

    implementation(libs.hoplite.yaml)
    implementation(libs.arrow.core)
    implementation(libs.fabric8.kubernetes.client)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.opentelemetry.api)
    implementation(libs.graphql.client)
    implementation(libs.jackson.databind)
    implementation(variantOf(libs.netty.resolver.dns.native.macos) { classifier("osx-aarch_64") })
    implementation(libs.bundles.logging)
    implementation(libs.bundles.grpc)

    testImplementation(libs.bundles.kotest)
}

application {
    mainClass = "de.unistuttgart.iste.sqa.clara.MainKt"
}

tasks.test {
    useJUnitPlatform()
}

sourceSets {
    main {
        proto {
            srcDir(rootDir.resolve("clara-protos"))
        }
    }
}

protobuf {
    protoc {
        artifact = libs.protobuf.protoc.get().toString()
    }

    plugins {
        create("grpc") {
            artifact = libs.grpc.java.protocGen.get().toString()
        }
        create("grpckt") {
            artifact = "${libs.grpc.kotlin.protocGen.get()}:jdk8@jar"
        }
    }

    generateProtoTasks {
        all().forEach {
            it.plugins {
                create("grpc")
                create("grpckt")
            }
            it.builtins {
                create("kotlin")
            }
        }
    }
}

graphql {
    client {
        allowDeprecatedFields = true
        schemaFile = rootDir.resolve("clara-graphql/gropius/schema.graphqls")
        packageName = "de.unistuttgart.iste.sqa.gropius"
        queryFileDirectory = rootDir.resolve("clara-graphql/gropius").path
    }
}

tasks.processResources {
    dependsOn(generateBuildInformation)

    sourceSets.main {
        resources {
            // automatically add the generated build information to the resources of the artefact
            srcDir(generateBuildInformation.map { it.destinationFile.get().asFile.parentFile })
        }
    }
}

val generateBuildInformation = tasks.register<WriteProperties>("generateBuildInformation") {
    group = "build"
    description = "Generate the properties file containing information about the build."

    property("version", buildInformation.appVersion)
    property("build-time", buildInformation.buildTime)
    property("git-branch", buildInformation.gitBranchString)
    property("git-commit", buildInformation.gitCommit)

    destinationFile = project.layout.buildDirectory.get().dir("build-information").file("build-information.properties")
}

val standaloneJar = tasks.register<Jar>("standaloneJar") {
    dependsOn(tasks.classes)

    group = "build"
    description = "Build a standalone jar which contains all dependencies, also known as a 'fat jar'."
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    archiveClassifier = "standalone"

    manifest {
        attributes["Main-Class"] = application.mainClass.get()
        attributes["Implementation-Title"] = project.name
        attributes["Implementation-Description"] = "Cloud Architecture Recovery Assistant"
        attributes["Implementation-Version"] = project.version.toString()
        attributes["Implementation-Build-Date"] = buildInformation.buildTime
        attributes["Created-By"] = "Gradle ${gradle.gradleVersion}"
        attributes["Build-Git-Branch"] = buildInformation.gitBranchString
        attributes["Build-Git-Commit"] = buildInformation.gitCommit
        attributes["Build-Jdk"] = "${System.getProperty("java.version")} (${System.getProperty("java.vendor")} ${System.getProperty("java.vm.version")})"
        attributes["Sealed"] = true
    }

    from(sourceSets.main.get().output)
    from(configurations.runtimeClasspath.get().filter { it.name.endsWith("jar") }.map { zipTree(it) })
}

val copyStandaloneJarIntoDockerfileDirectory = tasks.register<Copy>("copyStandaloneJarIntoDockerfileDirectory") {
    dependsOn(standaloneJar)

    group = "docker"
    description = "Copy the standalone jar of the application to the directory of the Dockerfile."

    from(standaloneJar)
    into(project.layout.buildDirectory.dir("docker"))
}

val createDockerfile = tasks.register<Dockerfile>("createDockerfile") {
    group = "docker"
    description = "Create the Dockerfile for the image."

    // create the minified JRE

    from("eclipse-temurin:21-alpine as jre-build-stage")

    runCommand(
        "\$JAVA_HOME/bin/jlink" +
                " --add-modules java.base" +
                " --add-modules java.desktop" +
                " --add-modules java.management" +
                " --add-modules java.naming" +
                " --add-modules java.net.http" +
                " --add-modules java.sql" +
                " --add-modules java.xml" +
                " --add-modules jdk.crypto.ec" +
                " --add-modules jdk.unsupported" +
                " --no-man-pages" +
                " --no-header-files" +
                " --strip-debug" +
                " --compress=zip-6" +
                " --output /jre"
    )

    // create the actual image

    from("alpine:3.25")

    arg("CREATION_TIME")

    label(
        mapOf(
            "org.opencontainers.image.title" to project.name,
            "org.opencontainers.image.description" to "Cloud Architecture Recovery Assistant",
            "org.opencontainers.image.created" to "\$CREATION_TIME",
            "org.opencontainers.image.version" to buildInformation.appVersion,
            "org.opencontainers.image.revision" to buildInformation.gitCommit,
            "org.opencontainers.image.source" to "https://github.com/ccims/clara",
            "org.opencontainers.image.url" to "https://github.com/ccims/clara",
        )
    )

    runCommand("addgroup --system --gid 1337 clara")
    runCommand("adduser --disabled-password --no-create-home --system --uid 1337 --ingroup clara clara")
    runCommand("apk add graphviz")

    workingDir("/app")
    runCommand("chown -R clara:clara /app")

    copyFile("--chown=clara:clara --from=jre-build-stage /jre", "/jre")
    copyFile("--chown=clara:clara ${project.name}-${project.version}-${standaloneJar.get().archiveClassifier.get()}.jar", "/app/${project.name}.jar")

    user("clara")
    defaultCommand("/jre/bin/java", "-jar", "${project.name}.jar")
}

val buildImage = tasks.register<DockerBuildImage>("buildImage") {
    dependsOn(createDockerfile, copyStandaloneJarIntoDockerfileDirectory)

    group = "docker"
    description = "Build the CLARA Docker image."

    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    val creationTimeFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssX")
    val creationTime = creationTimeFormat.format(Date())

    buildArgs = mapOf("CREATION_TIME" to creationTime)

    images = dockerImages()
}

val pushImage = tasks.register<DockerPushImage>("pushImage") {
    dependsOn(buildImage)

    group = "docker"
    description = "Push the CLARA Docker image to the container registry."

    images = dockerImages()
}

fun dockerImages(): List<String> {
    val gitBranch = buildInformation.gitBranch
    val dockerImageTag = when (gitBranch) {
        is GitUtils.Branch.Main -> "v${project.version}"
        is GitUtils.Branch.None -> "v${project.version}-unknown"
        // branch names can contain characters that are not allowed in tags, for example 'feature/xyz'
        is GitUtils.Branch.Other -> "v${project.version}-${gitBranch.name.replace(Regex("[^A-Za-z0-9_.-]"), "-")}".take(128)
    }

    return buildList {
        add("$dockerImageName:$dockerImageTag")

        if (gitBranch == GitUtils.Branch.Main) {
            add("$dockerImageName:latest")
        }
    }
}

class BuildInformation(project: Project) {

    private val git = GitUtils(project)

    val appVersion = project.version.toString()
    val gitCommit = git.currentCommitId()
    val gitBranch = git.currentBranch()

    val buildTime: String = let {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        val buildTimeFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssX")

        buildTimeFormat.format(Date())
    }

    val gitBranchString = when (gitBranch) {
        is GitUtils.Branch.Main -> "main"
        is GitUtils.Branch.None -> "<unknown>"
        is GitUtils.Branch.Other -> gitBranch.name
    }
}

class GitUtils(private val project: Project) {

    sealed interface Branch {

        object Main : Branch

        object None : Branch

        @JvmInline
        value class Other(val name: String) : Branch
    }

    fun currentBranch(): Branch {
        val branch = git("rev-parse", "--abbrev-ref", "HEAD") ?: run {
            project.logger.warn("Unable to determine current branch!")
            return Branch.None
        }

        if (branch == "HEAD") {
            project.logger.warn("Unable to determine current branch: Project is checked out with detached head!")
            return Branch.None
        }

        if (branch == "main") {
            return Branch.Main
        }

        return Branch.Other(branch)
    }

    fun currentCommitId(): String {
        return git("rev-parse", "HEAD") ?: run {
            project.logger.warn("Unable to determine current git commit ID!")
            "<unknown>"
        }
    }

    private fun git(vararg arguments: String): String? {
        return try {
            project.providers
                .exec { commandLine("git", *arguments) }
                .standardOutput.asText.get().trim()
        } catch (ex: Exception) {
            project.logger.warn("Running git failed: ${ex.message}")
            null
        }
    }
}
