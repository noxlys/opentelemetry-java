/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.metrics;

import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.Meter;
import io.opentelemetry.api.metrics.MeterBuilder;
import io.opentelemetry.common.impl.ApiUsageLogger;
import io.opentelemetry.sdk.common.internal.ComponentRegistry;
import javax.annotation.Nullable;

class SdkMeterBuilder implements MeterBuilder {

  private final ComponentRegistry<SdkMeter> registry;
  private final String instrumentationScopeName;
  @Nullable private String instrumentationScopeVersion;
  @Nullable private String schemaUrl;
  private Attributes attributes = Attributes.empty();

  SdkMeterBuilder(ComponentRegistry<SdkMeter> registry, String instrumentationScopeName) {
    this.registry = registry;
    this.instrumentationScopeName = instrumentationScopeName;
  }

  @Override
  public MeterBuilder setSchemaUrl(String schemaUrl) {
    this.schemaUrl = schemaUrl;
    return this;
  }

  @Override
  public MeterBuilder setInstrumentationVersion(String instrumentationScopeVersion) {
    this.instrumentationScopeVersion = instrumentationScopeVersion;
    return this;
  }

  @Override
  public MeterBuilder setAttributes(Attributes attributes) {
    if (attributes == null) {
      ApiUsageLogger.logNullParam(MeterBuilder.class, "setAttributes", "attributes");
      return this;
    }
    this.attributes = attributes;
    return this;
  }

  @Override
  public Meter build() {
    return registry.get(
        instrumentationScopeName, instrumentationScopeVersion, schemaUrl, attributes);
  }
}
