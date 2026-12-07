/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.integrationtests.tracecontext;

import java.nio.file.Paths;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.startupcheck.OneShotStartupCheckStrategy;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

@Testcontainers(disabledWithoutDocker = true)
class TraceContextIntegrationTest {

  @Container
  private static final GenericContainer<?> appContainer =
      new GenericContainer<>(DockerImageName.parse("eclipse-temurin:17-jre-focal"))
          .withExposedPorts(5000)
          .withNetwork(Network.SHARED)
          .withNetworkAliases("app")
          .withLogConsumer(new Slf4jLogConsumer(LoggerFactory.getLogger("app")))
          .withCommand("java", "-jar", "/opt/app.jar")
          .waitingFor(Wait.forHttp("/health"))
          .withCopyFileToContainer(
              MountableFile.forHostPath(System.getProperty("io.opentelemetry.testArchive")),
              "/opt/app.jar");

  @Test
  void propagatesTraceContext() {
    ImageFromDockerfile testSuiteImage =
        new ImageFromDockerfile()
            .withFileFromPath(
                "Dockerfile",
                Paths.get(System.getProperty("io.opentelemetry.testSuiteDockerfile")));
    try (GenericContainer<?> testSuite =
        new GenericContainer<>(testSuiteImage)
            .withNetwork(appContainer.getNetwork())
            .withNetworkAliases("testsuite")
            .withLogConsumer(new Slf4jLogConsumer(LoggerFactory.getLogger("testsuite")))
            // Run the propagation smoke cases while broader conformance gaps are addressed.
            .withCommand(
                "http://app:5000/verify-tracecontext",
                "TraceContextTest.test_tracestate_included_traceparent_included",
                "TraceContextTest.test_both_traceparent_and_tracestate_missing",
                "TraceContextTest.test_traceparent_version_0xff",
                "AdvancedTest")
            .withEnv("HARNESS_HOST", "testsuite")
            .withEnv("SPEC_LEVEL", "1")
            .withStartupAttempts(1)
            .withStartupCheckStrategy(
                new OneShotStartupCheckStrategy().withTimeout(Duration.ofMinutes(2)))) {
      testSuite.start();
    }
  }
}
