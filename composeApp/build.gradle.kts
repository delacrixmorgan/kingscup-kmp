import com.android.build.api.dsl.ApplicationExtension
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.jetbrains.compose.web.tasks.WebCompatibilityTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.zip.ZipFile
import javax.inject.Inject

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

/** The phone apps carry their version with them. The web version gets it from here. */
abstract class WriteWebVersion : DefaultTask() {
    @get:Input
    abstract val versionCode: Property<Int>

    @get:Input
    abstract val versionName: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun write() {
        outputDirectory.file("WebVersion.kt").get().asFile.writeText(
            """
            package com.delacrixmorgan.kingscup

            internal const val WEB_VERSION_CODE = "${versionCode.get()}"
            internal const val WEB_VERSION_NAME = "${versionName.get()}"

            """.trimIndent()
        )
    }
}

val writeWebVersion = tasks.register<WriteWebVersion>("writeWebVersion") {
    versionCode = provider { project.the<ApplicationExtension>().defaultConfig.versionCode }
    versionName = provider { project.the<ApplicationExtension>().defaultConfig.versionName }
    outputDirectory = layout.buildDirectory.dir("generated/webVersion")
}

/** Downloads files next to each other, and keeps the ones that are already there. */
abstract class DownloadFonts : DefaultTask() {
    /** The address of each file, with the name to save it as. */
    @get:Input
    abstract val files: MapProperty<String, String>

    /** SHA-256 of the files that have to stay the same, by address. */
    @get:Input
    abstract val hashes: MapProperty<String, String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun download() {
        val folder = outputDirectory.get().asFile
        val expected = files.get().values.map(folder::resolve).toSet()
        folder.walkTopDown().filter { it.isFile && it !in expected }.forEach { it.delete() }

        val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).followRedirects(HttpClient.Redirect.NORMAL).build()
        val threads = Executors.newFixedThreadPool(16)
        try {
            threads.invokeAll(files.get().map { (url, name) -> Callable { client.download(url, folder.resolve(name)) } }).forEach { it.get() }
        } finally {
            threads.shutdown()
        }
    }

    private fun HttpClient.download(url: String, file: File) {
        if (file.exists()) return
        val request = HttpRequest.newBuilder(URI(url)).timeout(Duration.ofMinutes(2)).build()
        var response = runCatching { send(request, HttpResponse.BodyHandlers.ofByteArray()) }
        repeat(2) {
            if (response.getOrNull()?.statusCode() != 200) response = runCatching { send(request, HttpResponse.BodyHandlers.ofByteArray()) }
        }
        val answer = response.getOrElse { throw GradleException("Couldn't download $url", it) }
        if (answer.statusCode() != 200) throw GradleException("Couldn't download $url: ${answer.statusCode()}")
        val hash = MessageDigest.getInstance("SHA-256").digest(answer.body()).joinToString("") { "%02x".format(it) }
        if (hash != (hashes.get()[url] ?: hash)) throw GradleException("$url is a different file than before")
        // Under another name first, so a build that is stopped halfway doesn't leave half a font behind
        file.parentFile.mkdirs()
        val unfinished = file.resolveSibling("${file.name}.unfinished").apply { writeBytes(answer.body()) }
        if (!unfinished.renameTo(file)) throw GradleException("Couldn't save $file")
    }
}

/** Cuts the fonts down to the letters of each language, see webFonts/subset.mjs. */
abstract class SubsetFonts @Inject constructor(private val exec: ExecOperations) : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val script: RegularFileProperty

    /** Has the subsetter and Lato in its node_modules, in the versions from kotlin-js-store. */
    @get:Internal
    abstract val npmProject: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val npmLock: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val emoji: RegularFileProperty

    @get:Internal
    abstract val commonMain: DirectoryProperty

    /** What the script reads from [commonMain]. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val texts: ConfigurableFileCollection

    @get:Internal
    abstract val node: Property<String>

    /** The fonts are in files/fonts, where Compose finds them. */
    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun subset() {
        exec.exec {
            commandLine(
                node.get(),
                script.get().asFile,
                npmProject.get().asFile,
                sources.get().asFile,
                commonMain.get().asFile,
                outputDirectory.dir("files/fonts").get().asFile,
            )
        }
    }
}

// The complete fonts, from Google's collection
val downloadFontSources = tasks.register<DownloadFonts>("downloadFontSources") {
    val sources = providers.fileContents(layout.projectDirectory.file("webFonts/sources.txt")).asText.map { text ->
        text.lines().filter { it.isNotBlank() && !it.startsWith("#") }.associate { it.substringAfter(" ") to it.substringBefore(" ") }
    }
    files = sources.map { source -> source.keys.associateWith { URI(it).path.substringAfterLast("/") } }
    hashes = sources
    outputDirectory = layout.buildDirectory.dir("webFonts/sources")
}

val subsetFonts = tasks.register<SubsetFonts>("subsetFonts") {
    val nodeSpec = project.the<NodeJsEnvSpec>()
    dependsOn(nodeSpec.run { project.nodeJsSetupTaskProvider }, ":kotlinNpmInstall", ":kotlinStoreYarnLock")
    script = layout.projectDirectory.file("webFonts/subset.mjs")
    emoji = layout.projectDirectory.file("webFonts/emoji.woff2")
    npmProject = rootProject.layout.buildDirectory.dir("js")
    npmLock = rootProject.layout.projectDirectory.file("kotlin-js-store/yarn.lock")
    sources = downloadFontSources.flatMap { it.outputDirectory }
    commonMain = layout.projectDirectory.dir("src/commonMain")
    texts.from(
        commonMain.asFileTree.matching {
            include("composeResources/values*/strings.xml", "composeResources/font/league_spartan_black.ttf")
            include("**/LocalePreference.kt", "**/AnimatedEmoji.kt", "**/EditedRule.kt", "**/Card.kt")
        }
    )
    node = nodeSpec.executable
    outputDirectory = layout.buildDirectory.dir("webFonts/composeResources")
}

/**
 * For letters and emoji that none of the app's fonts have, such as in a card that someone wrote. Compose would get these from
 * Google when they are needed, which tells Google about every visitor. The list is in Compose, so it changes along with it.
 */
val downloadFallbackFonts = tasks.register<DownloadFonts>("downloadFallbackFonts") {
    val compose = configurations.named("wasmJsCompileClasspath").flatMap { classpath ->
        classpath.incoming.artifactView { componentFilter { (it as? ModuleComponentIdentifier)?.module == "ui-wasm-js" } }.files.elements
    }
    val fontFile = Regex("(noto[a-z0-9]+/v\\d+/[\\w-]+(?:\\.\\d+)?\\.woff2)")
    files = compose.map { libraries ->
        val paths = libraries.flatMap { library ->
            ZipFile(library.asFile).use { zip ->
                zip.entries().asSequence().filter { !it.isDirectory }.toList().flatMap { entry ->
                    fontFile.findAll(zip.getInputStream(entry).readBytes().toString(Charsets.ISO_8859_1)).map { it.value }
                }
            }
        }.toSet()
        check(paths.size > 500) { "Compose keeps its list of fonts somewhere else now, only found ${paths.size}" }
        paths.associate { "https://fonts.gstatic.com/s/$it" to "fallback-fonts/$it" }
    }
    outputDirectory = layout.buildDirectory.dir("webFonts/fallback")
}

compose.resources {
    customDirectory(sourceSetName = "webMain", directoryProvider = subsetFonts.flatMap { it.outputDirectory })
}

tasks.withType<WebCompatibilityTask>().configureEach {
    wasmDistFiles.from(downloadFallbackFonts)
}

/** Puts the website together, with a list of its files in sw.js so it works without a connection. */
abstract class BuildWebsite @Inject constructor(private val files: FileSystemOperations) : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val distribution: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun build() {
        files.sync {
            from(distribution)
            into(outputDirectory)
            exclude("**/*.map", "**/.DS_Store")
        }
        val folder = outputDirectory.get().asFile
        val hashes = folder.walkTopDown().filter { it.isFile }.associate { it.relativeTo(folder).invariantSeparatorsPath to it }
            .filterKeys { it !in notInTheGame && notInTheGameFolders.none(it::startsWith) }
            .mapValues { (_, file) -> hashOf(file.readBytes()).take(16) }
            .toSortedMap()

        // Both builds share the resources and most of what Skia needs. The rest is named in the script of the build
        val scripts = listOf("originWasmComposeApp.js", "originJsComposeApp.js").associateWith { folder.resolve(it).readText() }
        val wasm = hashes.keys.filter { hashedWasm.matches(it) }
        val (forWasm, forJs) = scripts.map { (script, text) -> listOf(script) + wasm.filter { it in text } }
        check(forWasm.size > 1 && forJs.size > 1) { "Can't find the Wasm files that the two builds use" }
        val shared = hashes.keys.filter { it in pageFiles || it.startsWith("composeResources/") && !isForSomeLanguages(it) }
        check(pageFiles.all { it in shared }) { "These should be on the website: ${pageFiles - shared.toSet()}" }

        val worker = folder.resolve("sw.js")
        val filled = mapOf(
            "files" to hashes.entries.joinToString(",") { (path, hash) -> "${quote(path)}:${quote(hash)}" },
            "shared" to shared.joinToString(",", transform = ::quote),
            "wasm" to forWasm.joinToString(",", transform = ::quote),
            "js" to forJs.joinToString(",", transform = ::quote),
        ).entries.fold(worker.readText()) { text, (name, value) -> text.fill(name, value) }
        // From everything in it, so a change in the script itself is a new version as well
        worker.writeText(filled.fill("version", hashOf(filled.toByteArray()).take(16)))
    }

    /** Those are saved once someone uses the language. The fonts named "names" are for the list of languages, which has all of them. */
    private fun isForSomeLanguages(path: String): Boolean {
        val name = path.substringAfterLast("/")
        return when {
            "/files/fonts/" in path -> listOf("names_", "lato_", "emoji").none(name::startsWith)
            "/font/" in path -> name.startsWith("lato_") // Only for when the fonts above can't be loaded
            else -> "/values-" in path
        }
    }

    private fun String.fill(name: String, value: String): String {
        val place = "/*$name*/"
        check(split(place).size == 2) { "sw.js should have $place once" }
        return replace(place, value)
    }

    private fun quote(text: String) = "'$text'"

    private fun hashOf(content: ByteArray) = MessageDigest.getInstance("SHA-256").digest(content).joinToString("") { "%02x".format(it) }

    private companion object {
        val pageFiles = setOf(
            "index.html", "composeApp.js", "shaders.json", "manifest.webmanifest", "assets/icons/favicon.svg", "assets/icons/icon-192.png",
        )

        /** Only for others, such as app stores and search engines, or never asked for by the page. */
        val notInTheGame = setOf("sw.js", "sitemap.xml", "composeApp.js.LICENSE.txt", "assets/icons/og-image.png")
        /** The scripts name skiko.wasm as well, but load a copy that webpack named after its content. */
        val hashedWasm = Regex("[0-9a-f]{20}\\.wasm")

        val notInTheGameFolders = listOf("fallback-fonts/", "assets/screenshots/")
    }
}

tasks.register<BuildWebsite>("buildWebsite") {
    group = "build"
    description = "Builds the website in build/website, as it is published."
    distribution = tasks.named<WebCompatibilityTask>("composeCompatibilityBrowserDistribution").flatMap { it.outputDir }
    outputDirectory = layout.buildDirectory.dir("website")
}

kotlin {
    // Adds phoneMain and phoneTest, for what Android and iOS share but a browser doesn't have, such as files
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("phone") {
                withAndroidTarget()
                group("ios") { withIos() }
            }
        }
    }

    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    // Wasm for current browsers and JavaScript for older ones, both from webMain. The page picks one by itself.
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }
    js {
        browser()
        binaries.executable()
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.androidx.appcompat)
        }
        commonMain.dependencies {
            // Common
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.composeVM)
            implementation(libs.compottie)
            implementation(libs.confetti.kit)
            implementation(libs.kotlinx.serialization.json)

            // Firebase
            implementation(libs.gitlive.firebase.analytics)
            implementation(libs.gitlive.firebase.crashlytics)

            // Compose
            implementation(project.dependencies.platform(libs.compose.bom))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)

            // Material 3 decoupled from composeBOM (https://github.com/JetBrains/compose-multiplatform/releases/tag/v1.9.0-beta01)
            implementation(libs.material3)
            implementation(libs.material3.adaptive)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.ui.tooling.preview)

            // AndroidX
            implementation(libs.androidx.datastore.preference)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.lifecycle.viewmodel.navigation3)
            implementation(libs.androidx.navigation3.ui)
            implementation(libs.androidx.navigationevent.compose)
        }
        webMain {
            kotlin.srcDir(writeWebVersion)
            dependencies {
                implementation(libs.kotlinx.browser)
            }
        }
        // Only for subsetFonts, so not in the app itself
        jsMain.dependencies {
            implementation(devNpm("lato-font", libs.versions.npm.lato.get()))
            implementation(devNpm("subset-font", libs.versions.npm.subsetFont.get()))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        // Opens the real screens on this computer, without a phone or an emulator
        androidUnitTest.dependencies {
            implementation(libs.compose.ui.test.junit4)
            implementation(libs.robolectric)
        }
    }
}

configure<ApplicationExtension> {
    namespace = "com.delacrixmorgan.kingscup"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.delacrixmorgan.kingscup"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 86
        versionName = "2026.10"
    }
    // Without this the build looks in src/main, and leaves the profiles out without a word.
    sourceSets.getByName("main").baselineProfiles.directories.add("src/androidMain/baselineProfiles")
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        // Crashlytics collection is read from the manifest on first launch; the runtime toggle only applies from the next launch.
        // Analytics starts before the runtime toggle runs, so it is set here as well.
        getByName("debug") {
            manifestPlaceholders["crashlyticsEnabled"] = false
            manifestPlaceholders["analyticsEnabled"] = false
        }
        getByName("release") {
            // R8 in full mode. The libraries bring their own rules, so the app only needs the ones in proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            manifestPlaceholders["crashlyticsEnabled"] = true
            manifestPlaceholders["analyticsEnabled"] = true
        }
        // As fast as the release build, but signed for a test phone and without reporting to Firebase.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            manifestPlaceholders["crashlyticsEnabled"] = false
            manifestPlaceholders["analyticsEnabled"] = false
            configure<CrashlyticsExtension> { mappingFileUploadEnabled = false } // Only for what is in the store
        }
        // To record the profiles in src/androidMain/baselineProfiles, which need the names from before R8.
        create("profile") {
            initWith(getByName("benchmark"))
            matchingFallbacks += "release"
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    debugImplementation(libs.compose.ui.tooling)
}
