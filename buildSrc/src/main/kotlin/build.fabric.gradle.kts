import buildlogic.Utils
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import net.fabricmc.loom.task.RemapJarTask

plugins {
    id("build.common")
    id("net.fabricmc.fabric-loom")
    id("maven-publish")
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "${rootProject.name}-tests"
        enableGameTests = true
        enableClientGameTests = true
        eula = true
        clearRunDirectory = true
        username = "Player0"
    }
}

val workingDir = project.projectDir.toPath()
val tmpDir = System.getProperty("java.io.tmpdir")

loom {
    runs {
        getByName("client") {
            runDir = "run/client"
            ideConfigGenerated(false)
            client()
        }
        getByName("server") {
            runDir = "run/server"
            ideConfigGenerated(false)
            server()
        }
        getByName("gameTest") {
            val randomString = List(16) { ('a'..'z').random() }.joinToString("")
            val tmpRunDir = file("${tmpDir}/gt_${randomString}").toPath()
            runDir = workingDir.relativize(tmpRunDir).toString()
        }
        getByName("clientGameTest") {
            val randomString = List(16) { ('a'..'z').random() }.joinToString("")
            val tmpRunDir = file("${tmpDir}/gtc_${randomString}").toPath()
            runDir = workingDir.relativize(tmpRunDir).toString()
        }
        register("testClient") {
            name = "Test Client"
            runDir = "run/testClient"
            ideConfigGenerated(false)
            client()
            source(sourceSets.getByName("gametest"))
        }
        register("testServer") {
            name = "Test Server"
            runDir = "run/testServer"
            ideConfigGenerated(false)
            server()
            source(sourceSets.getByName("gametest"))
        }
    }
    mixin {
        defaultRefmapName = "${rootProject.name}.refmap.json"
    }
}

val archiveName = Utils.getArchiveName(project)
Utils.setupResources(project, rootProject, "fabric.mod.json")


val jarTask = tasks.named<Jar>("jar")

val mavenJar by tasks.registering(Jar::class) {
    dependsOn(jarTask)
    inputs.file(jarTask.flatMap { it.archiveFile })

    archiveClassifier.set("maven")

    from({ zipTree(jarTask.get().archiveFile.get().asFile) }) {
        exclude("META-INF/jars/**")
    }

    doLast {
        val outJar = archiveFile.get().asFile
        val tempDir = temporaryDir.resolve("stripped")
        delete(tempDir)

        copy {
            from(zipTree(outJar))
            into(tempDir)
        }

        val modJsonFile = tempDir.resolve("fabric.mod.json")
        if (modJsonFile.exists()) {
            @Suppress("UNCHECKED_CAST")
            val json = JsonSlurper().parse(modJsonFile) as MutableMap<String, Any?>
            if (json.remove("jars") != null) {
                modJsonFile.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(json)))
            }
        }

        ant.invokeMethod(
            "zip",
            mapOf("destfile" to outJar, "basedir" to tempDir)
        )
    }
}


publishing {
    publications.create<MavenPublication>("maven") {
        artifactId = if(rootProject == project) {
            project.name
        } else {
            rootProject.name + "-" + project.name
        }
        artifact(mavenJar) {
            builtBy(mavenJar)
            classifier = null
        }
    }

    if (project.hasProperty("pubUrl")) {

        var url: String = project.properties["pubUrl"] as String
        url += if((version as String).endsWith("-SNAPSHOT")) {
            "snapshots"
        } else {
            "releases"
        }

        repositories.maven(url) {
            name = "pub"
            credentials(PasswordCredentials::class.java)
        }
    }
}

