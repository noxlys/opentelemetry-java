/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.autoconfigure.declarativeconfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.opentelemetry.api.config.DeclarativeConfigException;
import io.opentelemetry.api.config.DeclarativeConfigProperties;
import io.opentelemetry.sdk.autoconfigure.declarativeconfig.model.OpenTelemetryConfigurationModel;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class DeclarativeConfigurationErrorPathTest {

  @Test
  void parse_populatesModelPaths() {
    String yaml =
        "file_format: \"1.2\"\n"
            + "tracer_provider:\n"
            + "  processors:\n"
            + "    - batch:\n"
            + "        exporter:\n"
            + "          console: {}\n";
    OpenTelemetryConfigurationModel model =
        DeclarativeConfiguration.parse(
            new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

    assertThat(model.getPath()).isEmpty();
    assertThat(model.getTracerProvider().getPath()).isEqualTo(".tracer_provider");
    assertThat(model.getTracerProvider().getProcessors().get(0).getPath())
        .isEqualTo(".tracer_provider.processors[0]");
    assertThat(model.getTracerProvider().getProcessors().get(0).getBatch().getPath())
        .isEqualTo(".tracer_provider.processors[0].batch");
    assertThat(model.getTracerProvider().getProcessors().get(0).getBatch().getExporter().getPath())
        .isEqualTo(".tracer_provider.processors[0].batch.exporter");
  }

  @Test
  void configProperties_exposesPaths() {
    String yaml =
        "file_format: \"1.2\"\n"
            + "tracer_provider:\n"
            + "  processors:\n"
            + "    - batch:\n"
            + "        exporter:\n"
            + "          console: {}\n";
    DeclarativeConfigProperties properties =
        DeclarativeConfiguration.toConfigProperties(
            new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));

    assertThat(properties.getPath()).isEmpty();
    assertThat(properties.getStructured("tracer_provider").getPath()).isEqualTo(".tracer_provider");
    assertThat(
            properties
                .getStructured("tracer_provider")
                .getStructuredList("processors")
                .get(0)
                .getStructured("batch")
                .getStructured("exporter")
                .getPath())
        .isEqualTo(".tracer_provider.processors[0].batch.exporter");
    assertThat(DeclarativeConfigProperties.empty().getPath()).isEmpty();
  }

  @Test
  void missingRequiredProperty_includesDocumentPath() {
    String yaml =
        "file_format: \"1.2\"\n" + "tracer_provider:\n" + "  processors:\n" + "    - batch: {}\n";

    assertThatThrownBy(() ->
            DeclarativeConfiguration.parseAndCreate(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))))
        .isInstanceOf(DeclarativeConfigException.class)
        .hasMessage(".tracer_provider.processors[0].batch.exporter is required but is null");
  }

  @Test
  void missingMetricReaderExporter_includesDocumentPath() {
    String yaml =
        "file_format: \"1.2\"\n" + "meter_provider:\n" + "  readers:\n" + "    - periodic: {}\n";

    assertThatThrownBy(() ->
            DeclarativeConfiguration.parseAndCreate(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))))
        .isInstanceOf(DeclarativeConfigException.class)
        .hasMessage(".meter_provider.readers[0].periodic.exporter is required but is null");
  }

  @Test
  void multipleKeysError_includesDocumentPath() {
    String yaml =
        "file_format: \"1.2\"\n"
            + "tracer_provider:\n"
            + "  processors:\n"
            + "    - batch:\n"
            + "        exporter:\n"
            + "          console: {}\n"
            + "      simple:\n"
            + "        exporter:\n"
            + "          console: {}\n";

    assertThatThrownBy(() ->
            DeclarativeConfiguration.parseAndCreate(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))))
        .isInstanceOf(DeclarativeConfigException.class)
        .hasMessage(
            ".tracer_provider.processors[0] span processor must have exactly one entry but has 2: [batch,simple]");
  }

  @Test
  void missingViewSelector_includesDocumentPath() {
    String yaml =
        "file_format: \"1.2\"\n" + "meter_provider:\n" + "  views:\n" + "    - stream: {}\n";

    assertThatThrownBy(() ->
            DeclarativeConfiguration.parseAndCreate(
                new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))))
        .isInstanceOf(DeclarativeConfigException.class)
        .hasMessage(".meter_provider.views[0].selector is required but is null");
  }
}
