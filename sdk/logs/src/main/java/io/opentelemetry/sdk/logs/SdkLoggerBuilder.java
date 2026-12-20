/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.logs;

import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.logs.LoggerBuilder;
import io.opentelemetry.common.impl.ApiUsageLogger;
import io.opentelemetry.sdk.common.internal.ComponentRegistry;
import javax.annotation.Nullable;

final class SdkLoggerBuilder implements LoggerBuilder {

  private final ComponentRegistry<SdkLogger> registry;
  private final String instrumentationScopeName;
  @Nullable private String instrumentationScopeVersion;
  @Nullable private String schemaUrl;
  private Attributes attributes = Attributes.empty();

  SdkLoggerBuilder(ComponentRegistry<SdkLogger> registry, String instrumentationScopeName) {
    this.registry = registry;
    this.instrumentationScopeName = instrumentationScopeName;
  }

  @Override
  public SdkLoggerBuilder setSchemaUrl(String schemaUrl) {
    this.schemaUrl = schemaUrl;
    return this;
  }

  @Override
  public SdkLoggerBuilder setInstrumentationVersion(String instrumentationScopeVersion) {
    this.instrumentationScopeVersion = instrumentationScopeVersion;
    return this;
  }

  @Override
  public SdkLoggerBuilder setAttributes(Attributes attributes) {
    if (attributes == null) {
      ApiUsageLogger.logNullParam(LoggerBuilder.class, "setAttributes", "attributes");
      return this;
    }
    this.attributes = attributes;
    return this;
  }

  @Override
  public SdkLogger build() {
    return registry.get(
        instrumentationScopeName, instrumentationScopeVersion, schemaUrl, attributes);
  }
}
