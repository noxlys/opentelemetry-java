import java.time.Duration

plugins {
  id("otel.java-conventions")

  id("com.gradleup.shadow")
}

description = "OpenTelemetry W3C Context Propagation Integration Tests"
otelJava.moduleName.set("io.opentelemetry.tracecontext.integration.tests")
otelJava.requireSuppressWarningsExplanation.set(false)

dependencies {
  implementation(project(":sdk:all"))
  implementation(project(":extensions:trace-propagators"))

  compileOnly("com.google.errorprone:error_prone_annotations")

  implementation("com.linecorp.armeria:armeria")

  testImplementation("org.testcontainers:testcontainers-junit-jupiter")
}

tasks {
  val shadowJar = named<Jar>("shadowJar") {
    archiveFileName.set("tracecontext-tests.jar")
    exclude("META-INF/*.kotlin_module") // not needed at runtime. avoids KotlinModuleMetadataTransformer warning

    manifest {
      attributes("Main-Class" to "io.opentelemetry.Application")
    }
  }

  withType(Test::class) {
    dependsOn(shadowJar)
    timeout.set(Duration.ofMinutes(5))

    val testSuiteDockerfile = layout.projectDirectory.file("docker/Dockerfile")
    inputs.file(testSuiteDockerfile)
    systemProperty("io.opentelemetry.testSuiteDockerfile", testSuiteDockerfile.asFile.absolutePath)
    jvmArgs("-Dio.opentelemetry.testArchive=${shadowJar.get().archiveFile.get().asFile.absolutePath}")
  }
}

// Skip ossIndexAudit on test module
tasks.named("ossIndexAudit") {
  enabled = false
}
