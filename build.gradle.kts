import mc.xalitoria.gradle.Load
import mc.xalitoria.gradle.RelativeLoad

plugins {
    kotlin("jvm")
    id("mc.xalitoria.conventions")
    id("mc.xalitoria.minecraft")
    alias(libs.plugins.shadow) apply false
}

subprojects {
    group = when (name) {
        "paper" -> "mc.xalitoria.uppercut.paper"
        else -> error("No group for $path")
    }
    version = "0.3.0"
}

tasks.named("build") {
    dependsOn(subprojects.map { "${it.path}:build" })
}

paper {
    name = "Uppercut"
    main = "mc.xalitoria.uppercut.paper.Uppercut"
    prefix = "Uppercut"
    author = "Xalitoria"
    authors += "audizian"
    website = "https://github.com/Xalitoria/uppercut"
    description = "Launch players into the air when punched, with cooldowns, fall-damage protection, and persistent toggles."
    apiVersion = "26.2"
    load = Load.POSTWORLD
    foliaSupported = true
    relocateSources = true
    serverDependencies {
        register("PlaceholderAPI") { load = RelativeLoad.BEFORE; required = false }
    }
}
