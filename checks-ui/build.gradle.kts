import org.gradle.api.artifacts.transform.*
import org.gradle.api.attributes.Attribute
import org.gradle.api.file.FileSystemLocation
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import java.util.zip.ZipFile

plugins { java }
repositories { mavenCentral(); google() }
val artifactType = Attribute.of("artifactType", String::class.java)
abstract class AarToJar : TransformAction<TransformParameters.None> {
    @get:InputArtifact @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val inputArtifact: Provider<FileSystemLocation>
    override fun transform(outputs: TransformOutputs) {
        val input = inputArtifact.get().asFile
        ZipFile(input).use { zip ->
            zip.getInputStream(zip.getEntry("classes.jar")).use { source ->
                outputs.file(input.nameWithoutExtension + ".jar").outputStream().use { source.copyTo(it) }
            }
        }
    }
}
dependencies {
    registerTransform(AarToJar::class) {
        from.attribute(artifactType, "aar"); to.attribute(artifactType, "jar")
    }
    compileOnly(files("../../tools/platform34/android-34/android.jar"))
    testCompileOnly(files("../../tools/platform34/android-34/android.jar"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.17")
    testImplementation("org.robolectric:android-all:14-robolectric-10818077")
}
configurations.configureEach { attributes.attribute(artifactType, "jar") }
sourceSets {
    main { java.setSrcDirs(listOf("../src/extension", "../../../../shared/glass-core/src/main/java")) }
    test { java.setSrcDirs(listOf("src/test/java")) }
}
tasks.named<JavaCompile>("compileTestJava") {
    exclude("**/BuWinLayoutTest.java")
    exclude("**/LiquidGlassSettingsTest.java")
    exclude("**/KeyboardGlassTest.java")
    exclude("**/BackdropLayerStateTest.java")
}
tasks.test {
    maxHeapSize = "2g"
    systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
    testLogging { events("passed", "failed", "skipped"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
