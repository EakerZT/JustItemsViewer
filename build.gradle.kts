plugins {
    java
    idea
    signing
    id("net.neoforged.moddev") version "2.0.144"
    id("com.vanniktech.maven.publish") version "0.37.0"
}

fun propertyValue(name: String) = providers.gradleProperty(name).get()

group = propertyValue("modGroup")
version = propertyValue("modVersion")

val minecraftVersion = propertyValue("minecraftVersion")
val modId = propertyValue("modId")
val javaVersion = propertyValue("modJavaVersion").toInt()
val publishTarget = providers.gradleProperty("publishTarget").orElse("central").get()
require(publishTarget in setOf("central", "eaker")) {
    "publishTarget must be 'central' or 'eaker'."
}

base {
    archivesName.set("$modId-$minecraftVersion-neoforge")
}

repositories {
    mavenLocal()
    mavenCentral()
    maven {
        url = uri("https://maven.eaker.xyz/releases")
        content { includeGroup("io.github.eakerzt") }
    }
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
    withSourcesJar()
}

mavenPublishing {
    coordinates(group.toString(), "$modId-$minecraftVersion-neoforge", version.toString())
    if (publishTarget == "central") {
        publishToMavenCentral(automaticRelease = false)
        signAllPublications()
    }

    pom {
        name.set(propertyValue("modName"))
        description.set(propertyValue("modDescription"))
        url.set("https://github.com/EakerZT/JustItemsViewer")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/license/mit")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("EakerZT")
                name.set(propertyValue("modAuthor"))
                url.set("https://github.com/EakerZT")
            }
        }
        scm {
            url.set("https://github.com/EakerZT/JustItemsViewer")
            connection.set("scm:git:https://github.com/EakerZT/JustItemsViewer.git")
            developerConnection.set("scm:git:ssh://git@github.com/EakerZT/JustItemsViewer.git")
        }
    }
}

if (publishTarget == "eaker") {
    publishing {
        repositories {
            maven {
                name = "Eaker"
                url = uri(providers.gradleProperty("eakerRepositoryUrl")
                    .orElse("https://maven.eaker.xyz/releases").get())
                // Local HTTP is supported for publishing through an encrypted SSH tunnel.
                isAllowInsecureProtocol = url.scheme == "http" && url.host in setOf("127.0.0.1", "localhost")
                credentials(PasswordCredentials::class)
            }
        }
    }
    tasks.register("publishToEaker") {
        group = "publishing"
        description = "Publishes JIV to the self-hosted Eaker Maven repository."
        dependsOn("publishAllPublicationsToEakerRepository")
    }
}

signing {
    // GnuPG includes the full issuer fingerprint for Central's public-key lookup.
    if (providers.gradleProperty("signing.gnupg.keyName").isPresent) {
        useGpgCmd()
    }
}

tasks.withType<Javadoc>().configureEach {
    options.encoding = "UTF-8"
    (options as StandardJavadocDocletOptions).addStringOption("Xdoclint:none", "-quiet")
}

val datagen = sourceSets.create("datagen") {
    compileClasspath += sourceSets.main.get().output.classesDirs
    compileClasspath += sourceSets.main.get().compileClasspath
    runtimeClasspath += output + compileClasspath
}

val generatedColors = layout.buildDirectory.dir("generated/resources/guiColors")
val generateGuiColors = tasks.register<JavaExec>("generateGuiColors") {
    dependsOn(tasks.named(datagen.classesTaskName))
    mainClass.set("eakerzt.jiv.common.gui.JivGuiColorsDataGenerator")
    classpath = datagen.runtimeClasspath
    args(generatedColors.get().asFile.absolutePath)
    outputs.dir(generatedColors)
}

sourceSets.main {
    resources.srcDir(generateGuiColors)
}

dependencies {
    implementation("org.jetbrains:annotations:26.0.2")
    implementation("io.github.eakerzt:etlib-$minecraftVersion-neoforge:${propertyValue("etlibVersion")}")
    testImplementation("org.junit.jupiter:junit-jupiter:${propertyValue("jUnitVersion")}")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

neoForge {
    version = propertyValue("neoforgeVersion")
    setAccessTransformers("src/main/resources/META-INF/accesstransformer.cfg")
    validateAccessTransformers = true
    addModdingDependenciesTo(sourceSets.test.get())
    mods {
        create(modId) {
            sourceSet(sourceSets.main.get())
            if (providers.gradleProperty("recipeScreenshots").orNull == "true") {
                sourceSet(sourceSets.test.get())
            }
        }
    }
    unitTest {
        enable()
        testedMod = mods.named(modId)
    }
    runs {
        create("client") {
            client()
            gameDirectory = file("run/client")
        }
        if (providers.gradleProperty("recipeScreenshots").orNull == "true") {
            create("recipeScreenshots") {
                client()
                sourceSet.set(sourceSets.test.get())
                gameDirectory = file("run/recipe-screenshots")
                systemProperty("jiv.recipeScreenshots", "true")
                systemProperty("jiv.recipeScreenshots.output", layout.buildDirectory.dir("recipe-screenshots/baseline").get().asFile.absolutePath)
                programArguments.addAll("--width", "1280", "--height", "720", "--quickPlaySingleplayer", "baseline")
                disableIdeRun()
            }
        }
        create("server") {
            server()
            gameDirectory = file("run/server")
            programArguments.add("nogui")
        }
    }
}

val resourceProperties = listOf(
    "modId", "modName", "modAuthor", "modDescription", "minecraftVersionRange",
    "neoforgeVersionRange", "neoforgeLoaderVersionRange", "etlibVersion"
).associateWith(::propertyValue) + ("version" to version.toString())

tasks.processResources {
    val expansionProperties = resourceProperties
    inputs.properties(resourceProperties)
    filesMatching(listOf("META-INF/neoforge.mods.toml", "pack.mcmeta")) {
        expand(expansionProperties)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaVersion)
}

tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.withType<Jar>().configureEach {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from("LICENSE.txt")
    from("NOTICE.txt")
    manifest.attributes(
        "Implementation-Title" to propertyValue("modName"),
        "Implementation-Version" to project.version,
        "Implementation-Vendor" to propertyValue("modAuthor")
    )
}

tasks.test {
    useJUnitPlatform()
}
