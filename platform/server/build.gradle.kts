import support.shadow.excludeDreamDisplaysSqliteNativeExtras
import support.stonecutter.StonecutterVersions
import support.stonecutter.VersionsJson
import org.gradle.kotlin.dsl.support.serviceOf

plugins {
    id("dreamdisplays.kotlin-conventions")
    id("dreamdisplays.serialization-conventions")
    id("dreamdisplays.shadow-conventions")
    alias(libs.plugins.paperweight)
    alias(libs.plugins.platformweaver)
}

val scVersions = gradle.extensions.getByType<StonecutterVersions>()
val activeStonecutterVersion = scVersions.active
fun scVersion(name: String): String = scVersions.get(name)

val isLegacyObfuscatedMinecraft = scVersion("minecraft.version").startsWith("1.")
val hasFabric = scVersions.getOrNull("fabric.api.version") != null
val hasNeoForge = scVersions.getOrNull("neoforge.version") != null

// Paper before 1.20.5 neither runs on Mojang names nor remaps plugins. Such versions (1.20.1) get their own build,
// compiled for that version, relocated under legacyPackage and reobfuscated to Spigot names; the pinned build then
// bundles it into the one Paper jar, where PaperBootstrap picks which of the two to run.
val isStandalonePaper = scVersions.getOrNull("paper.standalone") == "true"
val legacyPaperVersions = VersionsJson.load(rootProject.file("versions.json")).let { json ->
    json.allVersions.filter { json.propertiesFor(it)["paper.standalone"] == "true" }
}
val legacyPackage = "com.dreamdisplays.platform.v1_20_1.server"
fun legacyPaperJar(version: String) = layout.projectDirectory.file("build/$version/legacyPaper/dreamdisplays-paper-legacy.jar")

fun fancyModLoaderVersion(neoForgeVersion: String): String = when (neoForgeVersion) {
    "21.1.233" -> "4.0.42"
    "21.11.42" -> "10.0.36"
    else -> "11.0.13"
}

if (isLegacyObfuscatedMinecraft && hasFabric) {
    evaluationDependsOn(":platform:client:fabric")
}

// The Paper jar is one cross-version artifact (dispatches 1.21.1 through 26.x at runtime via
// ServerVersion), so it must always be compiled against this pinned Minecraft version: the oldest
// one on the Java 21 toolchain, matching the paper_build_version calc in .github/workflows/_build.yml.
// Building it on a newer, Java 25-only version (e.g. 26.2) would bake Java 25 bytecode into the one
// jar every supported server loads, breaking every Java 21 server (Paper 1.21.1 / 1.21.11).
val paperPinVersion = "1.21.11"
run {
    val pinnedJavaVersion = VersionsJson.load(rootProject.file("versions.json")).propertiesFor(paperPinVersion)["java.version"]
    check(pinnedJavaVersion == "21") {
        "versions.json's '$paperPinVersion' entry has java.version=$pinnedJavaVersion, expected 21. " +
                "The paperPinVersion in platform/server/build.gradle.kts must point at a Java 21 version."
    }
}

tasks.named("compileKotlin") {
    // Captured as plain values here, not referenced live inside doFirst below: referencing a value
    // declared in this script from within a task action captures the whole script object, which
    // the configuration cache can't serialize.
    val active = activeStonecutterVersion
    val pin = paperPinVersion
    val standalone = isStandalonePaper
    doFirst {
        require(active == pin || standalone) {
            "The Paper jar must be compiled with the active Stonecutter version pinned to $pin " +
                    "(active is $active). Run the root ':platform:server:buildPaper' task instead " +
                    "of building this module's tasks directly, or switch with " +
                    "./gradlew \"Set active project to $pin\" first."
        }
    }
}

if (activeStonecutterVersion == paperPinVersion) {
    tasks.build {
        dependsOn(tasks.shadowJar)
    }

    val buildLegacyPaper = legacyPaperVersions.map { legacyVersion ->
        tasks.register("buildLegacyPaper_${legacyVersion.replace('.', '_')}") {
            group = "build"
            description = "Builds the $legacyVersion Paper classes bundled into the Paper jar."
            val versionsJsonFile = rootProject.file("versions.json")
            val gradlewPath = rootProject.file("gradlew").absolutePath
            val rootDir = rootProject.projectDir
            val pinVersion = paperPinVersion
            outputs.file(legacyPaperJar(legacyVersion))
            outputs.upToDateWhen { false }
            doLast {
                val originalText = versionsJsonFile.readText()
                val legacyText = originalText.replaceFirst("\"active\": \"$pinVersion\"", "\"active\": \"$legacyVersion\"")
                check(legacyText != originalText) {
                    "Could not find \"active\": \"$pinVersion\" in versions.json to switch it to $legacyVersion."
                }
                versionsJsonFile.writeText(legacyText)
                try {
                    val exitCode = ProcessBuilder(gradlewPath, ":platform:server:reobfJar")
                        .directory(rootDir)
                        .redirectOutput(ProcessBuilder.Redirect.INHERIT)
                        .redirectError(ProcessBuilder.Redirect.INHERIT)
                        .start()
                        .waitFor()
                    check(exitCode == 0) { "Nested Gradle build for the $legacyVersion Paper classes failed with exit code $exitCode." }
                } finally {
                    versionsJsonFile.writeText(originalText)
                }
            }
        }
    }
    tasks.configureEach {
        if (this !in buildLegacyPaper.map { it.get() }) mustRunAfter(buildLegacyPaper)
    }
    tasks.shadowJar {
        dependsOn(buildLegacyPaper)
        val archives = serviceOf<ArchiveOperations>()
        val legacyJars = legacyPaperVersions.map { legacyPaperJar(it).asFile }
        val legacyPath = legacyPackage.replace('.', '/')
        legacyJars.forEach { jar ->
            from({ archives.zipTree(jar) }) { include("$legacyPath/**") }
        }
    }
} else if (isStandalonePaper) {
    tasks.named("build") {
        dependsOn("reobfJar")
    }
} else {
    val buildPaper = tasks.register("buildPaper") {
        group = "build"
        description = "Builds the cross-version Paper jar, pinning the active Stonecutter version to " +
                "$paperPinVersion (currently $activeStonecutterVersion) for a nested Gradle invocation."
        val versionsJsonFile = rootProject.file("versions.json")
        val gradlewPath = rootProject.file("gradlew").absolutePath
        val rootDir = rootProject.projectDir
        val pinVersion = paperPinVersion
        val currentVersion = activeStonecutterVersion
        doLast {
            val originalText = versionsJsonFile.readText()
            val pinnedText = originalText.replaceFirst(
                "\"active\": \"$currentVersion\"",
                "\"active\": \"$pinVersion\"",
            )
            check(pinnedText != originalText) {
                "Could not find \"active\": \"$currentVersion\" in versions.json to pin it to $pinVersion."
            }
            versionsJsonFile.writeText(pinnedText)
            try {
                val exitCode = ProcessBuilder(gradlewPath, ":platform:server:shadowJar")
                    .directory(rootDir)
                    .redirectOutput(ProcessBuilder.Redirect.INHERIT)
                    .redirectError(ProcessBuilder.Redirect.INHERIT)
                    .start()
                    .waitFor()
                check(exitCode == 0) { "Nested Gradle build for the pinned Paper jar failed with exit code $exitCode." }
            } finally {
                versionsJsonFile.writeText(originalText)
            }
        }
    }
    tasks.named("build") {
        setDependsOn(listOf(buildPaper))
    }
}

// Wholly Fabric / NeoForge files can't resolve on versions without those loaders (1.20.1 is Forge-only).
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    if (!hasFabric) exclude("**/*Fabric*.kt")
    if (!hasNeoForge) exclude("**/*NeoForge*.kt")
}

repositories {
    if (isLegacyObfuscatedMinecraft) {
        maven(rootProject.layout.projectDirectory.dir(".gradle/loom-cache/remapped_mods"))
    }
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://oss.sonatype.org/content/groups/public/")
    maven("https://jitpack.io")
    maven("https://maven.neoforged.net/releases")
    maven("https://prmaven.neoforged.net/NeoForge/pr3403")
    maven("https://prmaven.neoforged.net/NeoForge/pr3748")
    maven("https://maven.enginehub.org/repo/")
}

java {
    disableAutoTargetJvm()
}

platformweaver {
    target = "paper"
    chameleonsDir = null
}

dependencies {
    compileOnly(libs.platformweaverAnnotations)
}

dependencies {
    paperweight.devBundle("io.papermc.paper", scVersion("paper.api.version"))
    compileOnly(libs.jspecify)
    compileOnly(libs.luckpermsApi)
    compileOnly(libs.worldguardApi) {
        exclude(group = "com.google.guava", module = "guava")
        exclude(group = "com.google.code.gson", module = "gson")
        exclude(group = "it.unimi.dsi", module = "fastutil")
    }
    compileOnly(project(":core"))
    compileOnly(project(":platform:client:common"))
    compileOnly("net.fabricmc:sponge-mixin:0.17.3+mixin.0.8.7")
    if (hasNeoForge) {
        compileOnly("net.neoforged:neoforge:${scVersion("neoforge.version")}:universal")
        compileOnly("net.neoforged:bus:8.0.5")
        compileOnly("net.neoforged.fancymodloader:loader:${fancyModLoaderVersion(scVersion("neoforge.version"))}")
    }
    if (hasFabric) {
        compileOnly("net.fabricmc:fabric-loader:${scVersion("fabric.loader.version")}")
        if (isLegacyObfuscatedMinecraft) {
            compileOnly(project(path = ":platform:client:fabric", configuration = "mappedFabricApiElements"))
        } else {
            compileOnly("net.fabricmc.fabric-api:fabric-api:${scVersion("fabric.api.version")}")
        }
    }

    implementation(project(":core"))
    implementation(project(":util"))
    implementation(libs.kotlinxSerializationProtobuf)
    implementation(libs.kotlinxSerializationJson)
    implementation(libs.kotlinxCoroutinesCore)
    implementation(libs.kotlinxIoCore)
    implementation(libs.semver4j)
    implementation(libs.tomlj)
    implementation(libs.exposedCore)
    implementation(libs.exposedJdbc)
    implementation(libs.exposedMigrationJdbc)
    implementation(libs.hikari)
    implementation(libs.sqliteJdbc)
    implementation(libs.kotlinStdlib)
    implementation(libs.bstats)
    implementation(libs.caffeine)
}

sourceSets.main {
    resources.srcDir(project(":platform:resources").file("src/main/resources"))
    resources.exclude("assets/dreamdisplays/lang/client/**")
}

tasks.processResources {
    from(project(":platform:resources").file("src/main/resources/assets/dreamdisplays/lang/server/config.toml"))
    val projectVersion = version.toString()
    val props = mapOf(
        "version" to projectVersion,
        "paperMinecraftApi" to scVersion("paper.minecraft.api"),
    )
    inputs.properties(props)
    filteringCharset = Charsets.UTF_8.name()
    filesMatching("paper-plugin.yml") {
        expand(props)
    }
    val legacyMain = "$legacyPackage.PaperServer"
    from("src/main/resources/paper-plugin.yml") {
        rename { "plugin.yml" }
        expand(props)
        var skippingBlock = false
        filter { line ->
            when {
                line.startsWith("#") || line.startsWith("bootstrapper:") -> null
                line.startsWith("main:") -> "main: $legacyMain"
                line.startsWith("api-version:") -> "api-version: '1.18'"
                line == "dependencies:" -> {
                    skippingBlock = true
                    "softdepend: [LuckPerms, WorldGuard]"
                }
                line == "load-after:" -> {
                    skippingBlock = true
                    null
                }
                skippingBlock && line.startsWith(" ") -> null
                else -> {
                    skippingBlock = false
                    line
                }
            }
        }
    }
}

tasks.jar {
    enabled = false
}

tasks.shadowJar {
    archiveBaseName.set("dreamdisplays-paper")
    archiveVersion.set(rootProject.version.toString())
    if (isStandalonePaper) {
        // Mojang-named and only an intermediate: its reobfuscated copy (reobfJar below) is what gets bundled
        archiveClassifier.set("dev")
        destinationDirectory.set(layout.buildDirectory.dir("devlibs"))
        relocate("com.dreamdisplays.platform.server", legacyPackage)
    } else {
        manifest {
            attributes(
                "paperweight-mappings-namespace" to "mojang",
            )
        }
    }
    dependencies {
        exclude(dependency("org.jetbrains.kotlin:kotlin-reflect"))
        exclude(dependency("org.checkerframework:checker-qual"))
    }
    val prefix = "com.dreamdisplays.libs"
    listOf(
        "org.bstats",
        "org.tomlj",
        "org.semver4j",
        "com.github.benmanes.caffeine",
        "okhttp3",
        "okio",
        "org.jetbrains.exposed",
        "kotlinx.serialization",
        "kotlinx.io",
        "com.zaxxer.hikari",
    ).forEach { pack ->
        relocate(pack, "$prefix.$pack")
    }
    excludeDreamDisplaysSqliteNativeExtras()
}

tasks.withType<AbstractArchiveTask>().configureEach {
    archiveVersion.set(rootProject.version.toString())
}

if (isStandalonePaper) {
    tasks.named<io.papermc.paperweight.tasks.RemapJar>("reobfJar") {
        inputJar.set(tasks.shadowJar.flatMap { it.archiveFile })
        outputJar.set(legacyPaperJar(activeStonecutterVersion))
    }
}
