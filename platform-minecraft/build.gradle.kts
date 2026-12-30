import buildlogic.Utils

plugins {
    id("build.library")
    id("build.fabric")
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
        api(fabricApi.module(mod, "${fabricApiVersion}"))
    }

    api(project(":api"))
    api(project(":api-sql"))
    api(project(":api-sqlv2"))
    api(project(":codec-json"))
    api(project(":codec-binary"))

    include(project(":api")) { isTransitive = false }
    include(project(":api-sql")) { isTransitive = false }
    include(project(":api-sqlv2")) { isTransitive = false }
    include(project(":codec-json")) { isTransitive = false }
    include(project(":codec-binary")) { isTransitive = false }

    include(libs.zstd.jni)
    include(libs.h2)
    include(libs.sqlite.jdbc)
    include(libs.postgresql)
    include(libs.mysql.connector)
    include(libs.hikari)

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
