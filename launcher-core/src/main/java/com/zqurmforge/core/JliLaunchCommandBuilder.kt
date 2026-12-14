package com.zqurmforge.core

import java.io.File

/**
 * Builds the argument vector passed directly to the Android OpenJDK JLI entrypoint.
 * No shell is involved, so spaces in paths and player data remain single arguments.
 */
object JliLaunchCommandBuilder {
    fun build(
        plan: MinecraftLaunchPlan,
        runtime: InstalledJavaRuntime,
        nativeDirectory: File,
        extraClasspath: List<File> = emptyList()
    ): List<String> {
        require(plan.missingLibraries.isEmpty()) {
            "Cannot launch: ${plan.missingLibraries.size} Minecraft libraries are missing."
        }
        require(plan.unresolvedPlaceholders.isEmpty()) {
            "Cannot launch: unresolved metadata placeholders: ${plan.unresolvedPlaceholders.joinToString()}"
        }
        require(runtime.majorVersion == plan.javaMajorVersion) {
            "Selected Minecraft version requires Java ${plan.javaMajorVersion}, but Java ${runtime.majorVersion} was provided."
        }

        nativeDirectory.mkdirs()
        val args = plan.jvmArguments.toMutableList()
        if (args.none { it.startsWith("-Djava.home=") }) {
            args.add("-Djava.home=${runtime.home.absolutePath}")
        }
        if (args.none { it.startsWith("-Djava.library.path=") }) {
            args.add("-Djava.library.path=${nativeDirectory.absolutePath}")
        }
        if (args.none { it.startsWith("-Dorg.lwjgl.librarypath=") }) {
            args.add("-Dorg.lwjgl.librarypath=${nativeDirectory.absolutePath}")
        }

        val completeClasspath = (plan.classPath + extraClasspath)
            .distinctBy { it.absoluteFile.normalize().path }
            .joinToString(File.pathSeparator) { it.absolutePath }
        val classpathIndex = args.indexOfFirst {
            it == "-cp" || it == "-classpath" || it == "--class-path"
        }
        if (classpathIndex >= 0) {
            require(classpathIndex + 1 < args.size) { "JVM classpath option has no value." }
            args[classpathIndex + 1] = listOf(args[classpathIndex + 1], completeClasspath)
                .filter { it.isNotBlank() }
                .joinToString(File.pathSeparator)
        } else {
            args.add("-cp")
            args.add(completeClasspath)
        }
        args.add(plan.mainClass)
        args.addAll(plan.gameArguments)
        return args
    }
}
