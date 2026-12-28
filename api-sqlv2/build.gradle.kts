plugins {
    id("build.library")
    id("build.multiversion")
    id("build.publish")
}

dependencies {

    api(project(":api"))
    implementation(project(":api"))

    compileOnlyApi(libs.jetbrains.annotations)
    compileOnly(libs.jetbrains.annotations)
    implementation(libs.slf4j.api)

    implementation(libs.h2)
    implementation(libs.sqlite.jdbc)
    implementation(libs.postgresql)
    implementation(libs.mysql.connector)
    implementation(libs.hikari)

    testRuntimeOnly(libs.slf4j.simple)
}
