/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.api.trace;

import io.opentelemetry.api.common.Attributes;

/**
 * Builder class for creating {@link Tracer} instances.
 *
 * <p>{@link Tracer}s are identified by their scope name, version, and schema URL. These identifying
 * fields, along with attributes, combine to form the instrumentation scope, which is attached to
 * all spans produced by the {@link Tracer}.
 *
 * @since 1.4.0
 */
public interface TracerBuilder {

  /**
   * Set the scope schema URL of the resulting {@link Tracer}. Schema URL is part of {@link Tracer}
   * identity.
   *
   * @param schemaUrl The schema URL.
   * @return this
   */
  TracerBuilder setSchemaUrl(String schemaUrl);

  /**
   * Sets the instrumentation scope version of the resulting {@link Tracer}. Version is part of
   * {@link Tracer} identity.
   *
   * @param instrumentationScopeVersion The instrumentation scope version.
   * @return this
   */
  TracerBuilder setInstrumentationVersion(String instrumentationScopeVersion);

  /**
   * Sets the instrumentation scope attributes of the resulting {@link Tracer}. Attributes are
   * <i>not</i> part of {@link Tracer} identity.
   *
   * <p>Because attributes are not part of identity, obtaining multiple {@link Tracer}s with the
   * same name, version, and schema URL but different attributes is not advised: the attributes of
   * the first {@link Tracer} obtained are retained, and those of subsequent calls are ignored.
   *
   * <p>The default implementation is a no-op, retained for backwards compatibility with
   * implementations written before this method existed.
   *
   * @param attributes The instrumentation scope attributes.
   * @return this
   */
  default TracerBuilder setAttributes(Attributes attributes) {
    return this;
  }

  /**
   * Gets or creates a {@link Tracer} instance.
   *
   * @return a {@link Tracer} instance configured with the provided options.
   */
  Tracer build();
}
