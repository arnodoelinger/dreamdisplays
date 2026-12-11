import support.shadow.excludeDreamDisplaysSqliteNativeExtras
import support.shadow.includeDreamDisplaysSharedContents
import support.shadow.relocateDreamDisplaysSharedPackages
import support.stonecutter.StonecutterVersions

plugins {
    id("net.neoforged.moddev")
    id("maven-publish")
    id("dreamdisplays.kotlin-conventions")
    id("dreamdisplays.native-resources")
    id("dreamdisplays.shadow-conventions")
    alias(libs.plugins.platformweaver)
}

repositories {
    mavenCentral()
    maven("https://jitpack.io")
    maven("https://maven.fabricmc.net/")
    maven("https://repo.papermc.io/repository/maven-public/")
    maven(rootProject.layout.projectDirectory.dir(".gradle/loom-cache/remapped_mods")) {
        name = "fabricLoomRemappedMods"
    }
    maven("https://thedarkcolour.github.io/KotlinForForge/") {
        content { includeGroup("thedarkcolour") }
    }
    maven("https://maven.enginehub.org/repo/")
    maven("https://prmaven.neoforged.net/NeoForge/pr3403")
    maven("https://api.modrinth.com/maven") {
        content { includeGroup("maven.modrinth") }
    }
}

sourceSets.main {
    kotlin.srcDir(project(":platform:server").layout.buildDirectory.dir("generated/chisel/main/kotlin"))
    // Translations live once in :platform:resources and are pulled in here instead of being duplicated per platform.
    // The lang/client/ split is source-tree organization only; vanilla's language system requires the actual
    // jar to have client lang files directly under assets/dreamdisplays/lang/, so processResources flattens it back.
    resources.srcDir(project(":platform:resources").file("src/main/resources"))
    resources.exclude("assets/dreamdisplays/lang/client/**")
}

platformweaver {
    target = "neoforge"
    chameleonsDir = null
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    dependsOn(":platform:server:chiselSource")
}
tasks.matching { it.name == "sourcesJar" }.configureEach {
    dependsOn(":platform:server:chiselSource")
}

val scVersions = gradle.extensions.getByType<StonecutterVersions>()
val activeStonecutterVersion = scVersions.active
fun scVersion(name: String): String = scVersions.get(name)

fun mainSourceSetOf(path: String): SourceSet =
    project(path).extensions.getByType(SourceSetContainer::class.java).getByName("main")

// TODO: 26.4 has no Kotlin for Forge release yet, replace in future
fun kotlinForForgeVersion(): String = when (scVersion("minecraft.version")) {
    "1.21.1" -> "5.12.0"
    "26.3" -> "6.5.0"
    "26.4" -> "[6.6.0,7)"
    else -> "6.3.0"
}

val vendoredLibraries: Configuration = configurations.create("vendoredLibraries") {
    isCanBeConsumed = false
    isCanBeResolved = true
    exclude(group = "org.jetbrains.kotlin")
    exclude(group = "org.jetbrains.kotlinx")
    exclude(group = "com.google.code.findbugs", module = "jsr305")
    exclude(group = "com.google.errorprone", module = "error_prone_annotations")
    exclude(group = "com.google.guava")
    exclude(group = "com.google.j2objc", module = "j2objc-annotations")
    exclude(group = "org.checkerframework", module = "checker-qual")
    exclude(group = "org.antlr", module = "antlr4-runtime")
    exclude(group = "org.slf4j")
}

val unpackVendoredLibraries = tasks.register<Sync>("unpackVendoredLibraries") {
    from(vendoredLibraries.elements.map { files -> files.map { zipTree(it) } })
    into(layout.buildDirectory.dir("vendoredLibraries"))
    exclude("module-info.class", "META-INF/versions/**")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

sourceSets.create("vendoredLibraries") {
    output.dir(unpackVendoredLibraries.map { it.destinationDir })
}

val isLegacyObfuscated = scVersion("minecraft.version").startsWith("1.")

// The rendertype package only exists from 1.21.11.
val hasRenderTypePackage = (scVersion("minecraft.version").split(".").map { it.toIntOrNull() ?: 0 } + listOf(0, 0, 0))
    .let { (major, minor, patch) -> major * 1_000_000 + minor * 1_000 + patch >= 1_021_011 }
if (isLegacyObfuscated) {
    evaluationDependsOn(":platform:client:fabric")
}

// Minecraft ships LWJGL 3.4.3 from 26.3 on, whose META-INF/versions/27 multi-release classes are
// Java-27 classfiles. The Architectury transformer's bundled ASM can't parse those, so leaving 3.4.3
// on the transformer's classpath fails transformProductionNeoForge with
// "Unsupported class file major version". Pinning the *build-time* resolution to 3.4.1 keeps the
// transformer readable; LWJGL is never bundled into a mod jar, so at runtime the game still loads
// whichever LWJGL it shipped with. Fabric is unaffected -- it resolves 3.4.1 already.
val shipsJava27Lwjgl = (scVersion("minecraft.version").split(".").map { it.toIntOrNull() ?: 0 } + listOf(0, 0, 0))
    .let { (major, minor, patch) -> major * 1_000_000 + minor * 1_000 + patch >= 26_003_000 }

configurations.all {
    resolutionStrategy.force("org.slf4j:slf4j-api:2.0.9")
    if (shipsJava27Lwjgl) {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.lwjgl") useVersion("3.4.1")
        }
    }
}

val isolatedSqliteJdbc = configurations.register("isolatedSqliteJdbc") {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
}

dependencies {
    compileOnly(libs.platformweaverAnnotations)
    compileOnly(libs.luckpermsApi)
    compileOnly(libs.worldguardApi) {
        exclude(group = "com.google.guava", module = "guava")
        exclude(group = "com.google.code.gson", module = "gson")
        exclude(group = "it.unimi.dsi", module = "fastutil")
    }
    compileOnly(libs.bstats)
    compileOnly("io.papermc.paper:paper-api:${scVersion("paper.api.version")}")
    compileOnly("net.fabricmc:fabric-loader:${scVersion("fabric.loader.version")}")
    if (isLegacyObfuscated) {
        compileOnly(project(path = ":platform:client:fabric", configuration = "mappedFabricApiElements"))
    } else {
        compileOnly("net.fabricmc.fabric-api:fabric-api:${scVersion("fabric.api.version")}")
    }
    implementation(project(":platform:client:common"))
    val kotlinForForge = "thedarkcolour:kotlinforforge-neoforge:${kotlinForForgeVersion()}"
    val kotlinForForgeResolves = runCatching {
        configurations.detachedConfiguration(dependencies.create(kotlinForForge)).apply { isTransitive = false }.resolve()
    }.isSuccess
    if (kotlinForForgeResolves) implementation(kotlinForForge) else implementation(libs.kotlinStdlib)
    implementation(libs.tomlj)
    implementation(libs.semver4j)
    implementation(libs.exposedCore)
    implementation(libs.exposedJdbc)
    implementation(libs.exposedMigrationJdbc)
    implementation(libs.hikari)
    runtimeOnly(libs.sqliteJdbc)
    runtimeOnly("maven.modrinth:cloth-config:${scVersion("cloth.config.version")}+neoforge")
    isolatedSqliteJdbc(libs.sqliteJdbc)
    vendoredLibraries(libs.tomlj)
    vendoredLibraries(libs.semver4j)
    vendoredLibraries(libs.caffeine)
    vendoredLibraries(libs.okhttp)
    vendoredLibraries(libs.okio)
    vendoredLibraries(libs.sqliteJdbc)
    vendoredLibraries(libs.exposedCore)
    vendoredLibraries(libs.exposedJdbc)
    vendoredLibraries(libs.exposedMigrationJdbc)
    vendoredLibraries(libs.hikari)
    vendoredLibraries(libs.newpipeExtractor)
    shadow(project(":core"))
    shadow(project(":api"))
    shadow(project(":shared"))
    shadow(project(":util"))
    shadow(project(":media:runtime"))
    shadow(project(":media:source"))
    shadow(project(":media:player"))
    shadow(project(":media:audio"))
    shadow(project(":platform:client:common"))
    shadow(libs.kotlinxSerializationProtobuf)
    shadow(libs.kotlinxSerializationJson)
    shadow(libs.kotlinStdlib)
    shadow(libs.tomlj)
    shadow(libs.semver4j)
    shadow(libs.caffeine)
    shadow(libs.okhttp)
    shadow(libs.okio)
    shadow(libs.exposedCore)
    shadow(libs.exposedJdbc)
    shadow(libs.exposedMigrationJdbc)
    shadow(libs.hikari)
    shadow(libs.newpipeExtractor)
}

neoForge {
    enable {
        version = scVersion("neoforge.version")
    }
    accessTransformers.from(file("src/main/resources/META-INF/accesstransformer.cfg"))
    mods {
        register("dreamdisplays") {
            sourceSet(sourceSets.main.get())
            sourceSet(mainSourceSetOf(":platform:client:common"))
            sourceSet(mainSourceSetOf(":core"))
            sourceSet(mainSourceSetOf(":api"))
            sourceSet(mainSourceSetOf(":shared"))
            sourceSet(mainSourceSetOf(":util"))
            sourceSet(mainSourceSetOf(":media:runtime"))
            sourceSet(mainSourceSetOf(":media:source"))
            sourceSet(mainSourceSetOf(":media:player"))
            sourceSet(mainSourceSetOf(":media:audio"))
            sourceSet(sourceSets["vendoredLibraries"])
        }
    }
    runs {
        register("neoClient") {
            client()
            // Dev runs get native-library debug logging by default
            environment("DD_NATIVE_LOG", System.getenv("DD_NATIVE_LOG") ?: "debug")
        }
        register("neoServer") {
            server()
            environment("DD_NATIVE_LOG", System.getenv("DD_NATIVE_LOG") ?: "debug")
        }
    }
}

tasks.processResources {
    from(project(":platform:resources").file("src/main/resources/assets/dreamdisplays/lang/client")) {
        into("assets/dreamdisplays/lang")
    }
    val projectVersion = project.version.toString()
    val neoForgeLoaderRange = scVersion("neoforge.loader.range")
    val minecraftRange = scVersion("neoforge.minecraft.range")
    val javaVersion = scVersion("java.version")
    val stripOitMixin = !hasRenderTypePackage
    inputs.property("version", projectVersion)
    inputs.property("neoforgeLoaderRange", neoForgeLoaderRange)
    inputs.property("minecraftRange", minecraftRange)
    inputs.property("javaVersion", javaVersion)
    inputs.property("stripOitMixin", stripOitMixin)
    val iconKey = if (scVersion("minecraft.version").let { it == "26.3" || it == "26.4" }) "iconFile" else "logoFile"
    inputs.property("iconKey", iconKey)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(
            mapOf(
                "version" to projectVersion,
                "iconKey" to iconKey,
                "neoforgeLoaderRange" to neoForgeLoaderRange,
                "minecraftRange" to minecraftRange,
            )
        )
    }
    filesMatching(listOf("dreamdisplays.mixins.json", "dreamdisplays.server.mixins.json")) {
        expand(mapOf("javaVersion" to javaVersion))
        if (stripOitMixin) filter { line -> if ("\"DisplayOitPhase\"" in line) "" else line }
    }
    filesMatching("assets/dreamdisplays/version.txt") {
        expand(mapOf("version" to projectVersion))
    }
}

java {
    withSourcesJar()
}

val trimmedSqliteJdbc = tasks.register<Zip>("trimmedSqliteJdbc") {
    from(isolatedSqliteJdbc.map { configuration -> configuration.map { zipTree(it) } })
    excludeDreamDisplaysSqliteNativeExtras()
    archiveFileName.set("sqlite-jdbc.jar")
    destinationDirectory.set(layout.buildDirectory.dir("generated/isolatedSqliteJdbc"))
}

tasks.shadowJar {
    configurations = listOf(project.configurations.getByName("shadow"))
    archiveBaseName.set("dreamdisplays-neoforge")
    archiveVersion.set("$activeStonecutterVersion-${rootProject.version}")
    includeDreamDisplaysSharedContents()
    relocateDreamDisplaysSharedPackages()
    from(trimmedSqliteJdbc) {
        into("META-INF/dreamdisplays")
    }
}

tasks.withType<AbstractArchiveTask>().configureEach {
    archiveVersion.set("$activeStonecutterVersion-${rootProject.version}")
}
