plugins {
    id("dreamdisplays.kotlin-conventions")
    id("dreamdisplays.serialization-conventions")
}

dependencies {
    implementation(libs.caffeine)
    implementation(libs.semver4j)
    implementation(libs.tomlj)
    api(project(":api"))
    api(project(":shared"))
    api(project(":util"))
    api(libs.kotlinxSerializationProtobuf)
    compileOnly(libs.slf4jApi)
    testImplementation(libs.slf4jApi)
}

// Regenerates the committed .proto schema artifact from the @Serializable wire classes.
tasks.register<JavaExec>("generateProto") {
    group = "build"
    description = "Regenerates src/main/proto/dreamdisplays.proto from the packet classes."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.dreamdisplays.core.protocol.common.SchemaExporterKt")
    args(layout.projectDirectory.file("src/main/proto/dreamdisplays.proto").asFile.absolutePath)
}
