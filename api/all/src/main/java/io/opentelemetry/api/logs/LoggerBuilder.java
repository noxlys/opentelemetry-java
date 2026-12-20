/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.api.logs;

import io.opentelemetry.api.common.Attributes;

/**
 * Builder class for creating {@link Logger} instances.
 *
 * <p>{@link Logger}s are identified by their scope name, version, and schema URL. These identifying
 * fields, along with attributes, combine to form the instrumentation scope, which is attached to
 * all log records produced by the {@link Logger}.
 *
 * @since 1.27.0
 */
public interface LoggerBuilder {

  /**
   * Set the scope schema URL of the resulting {@link Logger}. Schema URL is part of {@link Logger}
   * identity.
   *
   * @param schemaUrl The schema URL.
   * @return this
   */
  LoggerBuilder setSchemaUrl(String schemaUrl);

  /**
   * Sets the instrumentation scope version of the resulting {@link Logger}. Version is part of
   * {@link Logger} identity.
   *
   * @param instrumentationScopeVersion The instrumentation scope version.
   * @return this
   */
  LoggerBuilder setInstrumentationVersion(String instrumentationScopeVersion);

  /**
   * Sets the instrumentation scope attributes of the resulting {@link Logger}. Attributes are
   * <i>not</i> part of {@link Logger} identity.
   *
   * <p>Because attributes are not part of identity, obtaining multiple {@link Logger}s with the
   * same name, version, and schema URL but different attributes is not advised: the attributes of
   * the first {@link Logger} obtained are retained, and those of subsequent calls are ignored.
   *
   * <p>The default implementation is a no-op, retained for backwards compatibility with
   * implementations written before this method existed.
   *
   * @param attributes The instrumentation scope attributes.
   * @return this
   */
  default LoggerBuilder setAttributes(Attributes attributes) {
    return this;
  }

  /**
   * Gets or creates a {@link Logger} instance.
   *
   * @return a {@link Logger} instance configured with the provided options.
   */
  Logger build();
}
