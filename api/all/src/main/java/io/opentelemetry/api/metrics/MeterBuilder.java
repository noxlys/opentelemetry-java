/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.api.metrics;

import io.opentelemetry.api.common.Attributes;

/**
 * Builder class for creating {@link Meter} instances.
 *
 * <p>{@link Meter}s are identified by their scope name, version, and schema URL. These identifying
 * fields, along with attributes, combine to form the instrumentation scope, which is attached to
 * all metrics produced by the {@link Meter}.
 *
 * @since 1.10.0
 */
public interface MeterBuilder {

  /**
   * Set the scope schema URL of the resulting {@link Meter}. Schema URL is part of {@link Meter}
   * identity.
   *
   * @param schemaUrl The schema URL.
   * @return this
   */
  MeterBuilder setSchemaUrl(String schemaUrl);

  /**
   * Sets the instrumentation scope version of the resulting {@link Meter}. Version is part of
   * {@link Meter} identity.
   *
   * @param instrumentationScopeVersion The instrumentation scope version.
   * @return this
   */
  MeterBuilder setInstrumentationVersion(String instrumentationScopeVersion);

  /**
   * Sets the instrumentation scope attributes of the resulting {@link Meter}. Attributes are
   * <i>not</i> part of {@link Meter} identity.
   *
   * <p>Because attributes are not part of identity, obtaining multiple {@link Meter}s with the same
   * name, version, and schema URL but different attributes is not advised: the attributes of the
   * first {@link Meter} obtained are retained, and those of subsequent calls are ignored.
   *
   * <p>The default implementation is a no-op, retained for backwards compatibility with
   * implementations written before this method existed.
   *
   * @param attributes The instrumentation scope attributes.
   * @return this
   */
  default MeterBuilder setAttributes(Attributes attributes) {
    return this;
  }

  /**
   * Gets or creates a {@link Meter} instance.
   *
   * @return a {@link Meter} instance configured with the provided options.
   */
  Meter build();
}
