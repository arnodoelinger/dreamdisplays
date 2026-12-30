import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinJvm

plugins {
    id("dreamdisplays.kotlin-conventions")
    id("dreamdisplays.serialization-conventions")
    id("com.vanniktech.maven.publish")
}

dependencies {
    api(libs.kotlinxSerializationCore)
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions.freeCompilerArgs.add("-Xno-source-debug-extension")
}

mavenPublishing {
    configure(KotlinJvm(javadocJar = JavadocJar.Empty()))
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
