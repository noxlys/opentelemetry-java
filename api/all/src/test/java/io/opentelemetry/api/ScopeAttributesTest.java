/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.logs.LoggerBuilder;
import io.opentelemetry.api.logs.LoggerProvider;
import io.opentelemetry.api.metrics.MeterBuilder;
import io.opentelemetry.api.metrics.MeterProvider;
import io.opentelemetry.api.trace.TracerBuilder;
import io.opentelemetry.api.trace.TracerProvider;
import org.junit.jupiter.api.Test;

/**
 * Verifies that the default {@code setAttributes} implementations are no-ops which preserve builder
 * chaining, and that no-op providers accept scope attributes without failing.
 */
class ScopeAttributesTest {

  private static final Attributes ATTRIBUTES = Attributes.builder().put("key", "value").build();

  @Test
  void noopTracerBuilder_AcceptsAttributes() {
    TracerBuilder builder = TracerProvider.noop().tracerBuilder("test");

    assertThat(builder.setAttributes(ATTRIBUTES)).isSameAs(builder);
    assertThat(
            builder
                .setInstrumentationVersion("1.0")
                .setSchemaUrl("http://url")
                .setAttributes(ATTRIBUTES)
                .build())
        .isSameAs(TracerProvider.noop().get("test"));
  }

  @Test
  void noopMeterBuilder_AcceptsAttributes() {
    MeterBuilder builder = MeterProvider.noop().meterBuilder("test");

    assertThat(builder.setAttributes(ATTRIBUTES)).isSameAs(builder);
    assertThat(
            builder
                .setInstrumentationVersion("1.0")
                .setSchemaUrl("http://url")
                .setAttributes(ATTRIBUTES)
                .build())
        .isSameAs(MeterProvider.noop().get("test"));
  }

  @Test
  void noopLoggerBuilder_AcceptsAttributes() {
    LoggerBuilder builder = LoggerProvider.noop().loggerBuilder("test");

    assertThat(builder.setAttributes(ATTRIBUTES)).isSameAs(builder);
    assertThat(
            builder
                .setInstrumentationVersion("1.0")
                .setSchemaUrl("http://url")
                .setAttributes(ATTRIBUTES)
                .build())
        .isSameAs(LoggerProvider.noop().get("test"));
  }
}
