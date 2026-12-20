/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.common.internal;

import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.internal.GuardedBy;
import io.opentelemetry.common.impl.ThrottlingLogger;
import io.opentelemetry.sdk.common.InstrumentationScopeInfo;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.annotation.Nullable;

/**
 * Component (tracer, meter, etc) registry class for all the provider classes (TracerProvider,
 * MeterProvider, etc.).
 *
 * <p>Components are identified by name, version, and schema. Name is required, but version and
 * schema are optional. Therefore, we have 4 possible scenarios for component keys:
 *
 * <ol>
 *   <li>Only name is provided, represented by {@link #componentByName}
 *   <li>Name and version are provided, represented by {@link #componentByNameAndVersion}
 *   <li>Name and schema are provided, represented by {@link #componentByNameAndSchema}
 *   <li>Name, version and schema are provided, represented by {@link
 *       #componentByNameVersionAndSchema}
 * </ol>
 *
 * <p>This class is internal and is hence not for public use. Its APIs are unstable and can change
 * at any time.
 *
 * @param <V> the type of the registered value.
 */
public final class ComponentRegistry<V> {

  private static final Logger internalLogger = Logger.getLogger(ComponentRegistry.class.getName());

  private final ThrottlingLogger logger = ThrottlingLogger.create(internalLogger);

  private final Map<String, ScopeComponent<V>> componentByName = new ConcurrentHashMap<>();
  private final Map<String, Map<String, ScopeComponent<V>>> componentByNameAndVersion =
      new ConcurrentHashMap<>();
  private final Map<String, Map<String, ScopeComponent<V>>> componentByNameAndSchema =
      new ConcurrentHashMap<>();
  private final Map<String, Map<String, Map<String, ScopeComponent<V>>>>
      componentByNameVersionAndSchema = new ConcurrentHashMap<>();

  private final Object lock = new Object();

  @GuardedBy("lock")
  private final Set<V> allComponents = Collections.newSetFromMap(new IdentityHashMap<>());

  private final Function<InstrumentationScopeInfo, V> factory;

  public ComponentRegistry(Function<InstrumentationScopeInfo, V> factory) {
    this.factory = factory;
  }

  /**
   * Returns the component associated with the {@code name}, {@code version}, and {@code schemaUrl}.
   * {@link Attributes} are not part of component identity. When a component with the same {@code
   * name}, {@code version}, and {@code schemaUrl} already exists, the {@link Attributes} it was
   * first created with are retained and the {@code attributes} of this call are ignored. A warning
   * is logged when this discards a non-empty set of {@code attributes}.
   */
  public V get(
      String name, @Nullable String version, @Nullable String schemaUrl, Attributes attributes) {
    ScopeComponent<V> scopeComponent;
    if (version != null && schemaUrl != null) {
      Map<String, Map<String, ScopeComponent<V>>> componentByVersionAndSchema =
          componentByNameVersionAndSchema.computeIfAbsent(
              name, unused -> new ConcurrentHashMap<>());
      Map<String, ScopeComponent<V>> componentBySchema =
          componentByVersionAndSchema.computeIfAbsent(version, unused -> new ConcurrentHashMap<>());
      scopeComponent =
          componentBySchema.computeIfAbsent(
              schemaUrl,
              schemaUrl1 ->
                  buildComponent(
                      InstrumentationScopeInfo.builder(name)
                          .setVersion(version)
                          .setSchemaUrl(schemaUrl1)
                          .setAttributes(attributes)
                          .build()));
    } else if (version != null) { // schemaUrl == null
      Map<String, ScopeComponent<V>> componentByVersion =
          componentByNameAndVersion.computeIfAbsent(name, unused -> new ConcurrentHashMap<>());
      scopeComponent =
          componentByVersion.computeIfAbsent(
              version,
              version1 ->
                  buildComponent(
                      InstrumentationScopeInfo.builder(name)
                          .setVersion(version1)
                          .setAttributes(attributes)
                          .build()));
    } else if (schemaUrl != null) { // version == null
      Map<String, ScopeComponent<V>> componentBySchema =
          componentByNameAndSchema.computeIfAbsent(name, unused -> new ConcurrentHashMap<>());
      scopeComponent =
          componentBySchema.computeIfAbsent(
              schemaUrl,
              schemaUrl1 ->
                  buildComponent(
                      InstrumentationScopeInfo.builder(name)
                          .setSchemaUrl(schemaUrl1)
                          .setAttributes(attributes)
                          .build()));
    } else { // schemaUrl == null && version == null
      scopeComponent =
          componentByName.computeIfAbsent(
              name,
              name1 ->
                  buildComponent(
                      InstrumentationScopeInfo.builder(name1).setAttributes(attributes).build()));
    }

    logIfAttributesIgnored(scopeComponent.scopeInfo, attributes);
    return scopeComponent.component;
  }

  /**
   * Logs a warning when {@code requested} attributes are non-empty and differ from the attributes
   * the scope was first created with, since the requested attributes are silently discarded.
   */
  private void logIfAttributesIgnored(
      InstrumentationScopeInfo existingScopeInfo, Attributes requested) {
    Attributes existing = existingScopeInfo.getAttributes();
    // Fast path: callers which requested no attributes have nothing discarded, and this covers the
    // overwhelmingly common case of a caller which never set attributes at all.
    if (requested.isEmpty() || existing.equals(requested)) {
      return;
    }
    logger.log(
        Level.WARNING,
        "Instrumentation scope "
            + scopeIdentity(existingScopeInfo)
            + " already exists with attributes "
            + existing
            + ". The attributes "
            + requested
            + " provided by this call are ignored, because instrumentation scope attributes are not"
            + " part of scope identity. Obtain this scope with consistent attributes to avoid"
            + " this.");
  }

  private static String scopeIdentity(InstrumentationScopeInfo scopeInfo) {
    return "[name="
        + scopeInfo.getName()
        + ", version="
        + scopeInfo.getVersion()
        + ", schemaUrl="
        + scopeInfo.getSchemaUrl()
        + "]";
  }

  private ScopeComponent<V> buildComponent(InstrumentationScopeInfo instrumentationScopeInfo) {
    V component = factory.apply(instrumentationScopeInfo);
    synchronized (lock) {
      allComponents.add(component);
    }
    return new ScopeComponent<>(instrumentationScopeInfo, component);
  }

  /**
   * Returns a {@code Collection} view of the registered components.
   *
   * @return a {@code Collection} view of the registered components.
   */
  public Collection<V> getComponents() {
    synchronized (lock) {
      return Collections.unmodifiableCollection(new ArrayList<>(allComponents));
    }
  }

  /**
   * A registered component, paired with the {@link InstrumentationScopeInfo} it was created with so
   * that later calls can detect when they supply conflicting scope attributes.
   */
  private static final class ScopeComponent<V> {
    private final InstrumentationScopeInfo scopeInfo;
    private final V component;

    private ScopeComponent(InstrumentationScopeInfo scopeInfo, V component) {
      this.scopeInfo = scopeInfo;
      this.component = component;
    }
  }
}
