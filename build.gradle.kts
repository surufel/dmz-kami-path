plugins {
    java
    idea
    id("net.minecraftforge.gradle") version "6.0.30"
    id("org.parchmentmc.librarian.forgegradle") version "1.+"
    id("org.spongepowered.mixin") version "0.7.38"
}

fun prop(name: String): String = providers.gradleProperty(name).get()

val modId = prop("mod_id")
val minecraftVersion = prop("minecraft_version")
val forgeVersion = prop("forge_version")
val dmzVersion = prop("dmz_version")

version = prop("mod_version")
group = prop("mod_group_id")

base { archivesName.set(modId) }

java { toolchain.languageVersion.set(JavaLanguageVersion.of(17)) }

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(17)
}

extensions.configure<org.spongepowered.asm.gradle.plugins.MixinExtension>("mixin") {
    add(sourceSets.main.get(), "kamipath.refmap.json")
    config("kamipath.mixins.json")
}

repositories {
    flatDir { dirs("libs") }
    maven {
        name = "GeckoLib"
        url = uri("https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/")
        content {
            includeGroupByRegex("software[.]bernie.*")
            includeGroup("com.eliotlash.mclib")
        }
    }
    maven { name = "Jared's maven"; url = uri("https://maven.blamejared.com/") }
    maven {
        name = "CurseMaven"
        url = uri("https://cursemaven.com")
        content { includeGroup("curse.maven") }
    }
    maven { name = "ModMaven"; url = uri("https://modmaven.dev") }
    maven { name = "Illusive Soulworks maven"; url = uri("https://maven.theillusivec4.top/") }
    mavenCentral()
}

minecraft {
    mappings(prop("mapping_channel"), prop("mapping_version"))
    copyIdeResources.set(true)

    runs {
        configureEach {
            workingDirectory(project.file("run"))
            property("forge.logging.console.level", "info")
            property("fml.earlyprogresswindow", "false")
            property("geckolib.disable_examples", "true")
            property("mixin.env.remapRefMap", "true")
            property("mixin.env.refMapRemappingFile", "${layout.buildDirectory.get()}/createSrgToMcp/output.srg")
            mods {
                create(modId) { source(sourceSets.main.get()) }
            }
        }
        create("client") { property("kamipath.probeClientHooks", "true") }
        create("server") { args("--nogui") }
    }
}

dependencies {
    minecraft("net.minecraftforge:forge:$minecraftVersion-$forgeVersion")
    annotationProcessor("org.spongepowered:mixin:0.8.7:processor")

    // DragonMineZ: local jar, see libs/README.md
    implementation(fg.deobf("blank:dragonminez:$dmzVersion"))

    // DMZ's mandatory dependencies
    implementation(fg.deobf("software.bernie.geckolib:geckolib-forge-1.20.1:4.8.3"))
    implementation("com.eliotlash.mclib:mclib:20")
    implementation(fg.deobf("com.github.glitchfiend:TerraBlender-forge:1.20.1-3.0.1.10"))
    compileOnly(fg.deobf("top.theillusivec4.curios:curios-forge:5.14.1+1.20.1:api"))
    runtimeOnly(fg.deobf("top.theillusivec4.curios:curios-forge:5.14.1+1.20.1"))

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.10.2")
}

tasks.test { useJUnitPlatform() }

tasks.processResources {
    val props = mapOf("mod_version" to project.version.toString())
    inputs.properties(props)
    filesMatching("META-INF/mods.toml") { expand(props) }
}

tasks.jar {
    manifest {
        attributes(
            "Specification-Title" to modId,
            "Specification-Version" to "1",
            "Implementation-Title" to project.name,
            "Implementation-Version" to project.version,
            "MixinConfigs" to "kamipath.mixins.json"
        )
    }
    finalizedBy("reobfJar")
}
