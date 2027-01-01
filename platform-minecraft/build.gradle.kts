import buildlogic.Utils

plugins {
    id("build.library")
    id("build.fabric")
    id("build.publish")
}

loom {
    accessWidenerPath = file("src/main/resources/midnightcfg.accesswidener")
}

Utils.setupResources(project, rootProject, "fabric.mod.json")

dependencies {

    val fabricApiVersion = "0.170.1+26.4.1"

    minecraft("com.mojang:minecraft:26.4.1")
    implementation("net.fabricmc:fabric-loader:0.20.1")

    // Fabric API
    val apiModules = listOf(
        "fabric-api-base",
        "fabric-lifecycle-events-v1"
    )
    for(mod in apiModules) {
        api(include(fabricApi.module(mod, "${fabricApiVersion}"))!!)
    }

    api(project(":api"))
    api(project(":api-sql"))
    api(project(":api-sqlv2"))
    api(project(":codec-json"))
    api(project(":codec-binary"))

    shadow(project(":api")) { isTransitive = false }
    shadow(project(":api-sql")) { isTransitive = false }
    shadow(project(":api-sqlv2")) { isTransitive = false }
    shadow(project(":codec-json")) { isTransitive = false }
    shadow(project(":codec-binary")) { isTransitive = false }

    shadow(libs.zstd.jni)
    shadow(libs.h2)
    shadow(libs.sqlite.jdbc)
    shadow(libs.postgresql)
    shadow(libs.mysql.connector)
    shadow(libs.hikari)

    compileOnly(libs.jetbrains.annotations)
    implementation(libs.slf4j.api)

    testRuntimeOnly(libs.slf4j.simple)


    // Gametest API modules
    val testApiModules = listOf(
        "fabric-gametest-api-v1",
        "fabric-registry-sync-v0"
    )
    for(mod in testApiModules) {
        gametestImplementation(fabricApi.module(mod, "${fabricApiVersion}"))
    }
}
