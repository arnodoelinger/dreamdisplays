import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinJvm
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    id("dreamdisplays.kotlin-conventions")
    id("dreamdisplays.serialization-conventions")
    id("org.jetbrains.dokka")
    id("com.vanniktech.maven.publish")
}

kotlin {
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
}

dependencies {
    api(libs.kotlinxSerializationCore)
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions.freeCompilerArgs.add("-Xno-source-debug-extension")
}

dokka {
    moduleName.set("dreamdisplays")

    dokkaSourceSets.configureEach {
        sourceLink {
            localDirectory.set(rootProject.layout.projectDirectory)
            remoteUrl("https://github.com/arnodoelinger/dreamdisplays/blob/main")
            remoteLineSuffix.set("#L")
        }

        perPackageOption {
            matchingRegex.set("""com\.dreamdisplays\.api\.internal(\..*)?""")
            suppress.set(true)
        }
    }
}

mavenPublishing {
    configure(KotlinJvm(javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml")))
    publishToMavenCentral(automaticRelease = true)
    if (providers.gradleProperty("signingInMemoryKey").isPresent) signAllPublications()

    coordinates("com.arnodoelinger", "dreamdisplays-api", version.toString())

    pom {
        name.set("Dream Displays API")
        description.set("Public API for integrating with Dream Displays.")
        url.set("https://github.com/arnodoelinger/dreamdisplays")
        licenses {
            license {
                name.set("LGPL-3.0 License")
                url.set("https://www.gnu.org/licenses/lgpl-3.0.html")
            }
        }
        developers {
            developer {
                id.set("arnodoelinger")
                name.set("Arno Dölinger")
            }
        }
        scm {
            url.set("https://github.com/arnodoelinger/dreamdisplays")
            connection.set("scm:git:https://github.com/arnodoelinger/dreamdisplays.git")
            developerConnection.set("scm:git:ssh://git@github.com/arnodoelinger/dreamdisplays.git")
        }
    }
}
