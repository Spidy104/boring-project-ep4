plugins {
    id("java")
    id("application")

}

group = "com.github"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

val javafxVersion = "21.0.3"
dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // https://mvnrepository.com/artifact/com.github.wendykierp/JTransforms
    implementation("com.github.wendykierp:JTransforms:3.1")

    // JavaFX dependencies for Windows
    implementation("org.openjfx:javafx-base:$javafxVersion:win")
    implementation("org.openjfx:javafx-controls:$javafxVersion:win")
    implementation("org.openjfx:javafx-graphics:$javafxVersion:win")
    implementation("org.openjfx:javafx-media:$javafxVersion:win")
}

application {
    mainClass.set("gui.app.MainApp")
}

// Enable Java 25 preview features for compile and run
// (Uncomment if you want to use preview features in your code)
tasks.withType<JavaCompile> {
    options.compilerArgs.add("--enable-preview")
}
tasks.withType<JavaExec> {
    val javafxModules = listOf(
        "javafx.controls",
        "javafx.graphics",
        "javafx.base",
        "javafx.media"
    )
    jvmArgs = listOf(
        "--enable-preview",
        "--module-path", configurations.runtimeClasspath.get().asPath,
        "--add-modules", javafxModules.joinToString(",")
    )
}

tasks.test {
    useJUnitPlatform()
}

// --- TESTING CLASSES ---
// These are the test classes referenced in the project:
// - FloatFIRTest: tests for FloatFIR (impulse, block/stream, edge cases, reset, getTaps, getMaxBlock)
// - SpscFloatRingTest: tests for SpscFloatRing (write/read, wraparound, zero, bounds, clear, offset)
// - SpectrogramTest: tests for Spectrogram (sine, silence, DC, Nyquist, short input)
//
// All test sources should be placed in src/test/java/ and use JUnit 5 annotations.
//
// Example test class usage:
//   @Test
//   @DisplayName("Impulse response is taps")
//   public void impulseResponseIsTaps() { ... }
//
// See src/test/java/ for full test implementations.
