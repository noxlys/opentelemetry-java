/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.autoconfigure.declarativeconfig.internal;

import static java.util.Objects.requireNonNull;

import io.opentelemetry.api.config.DeclarativeConfigException;
import io.opentelemetry.common.ComponentLoader;
import io.opentelemetry.sdk.autoconfigure.spi.internal.DeclarativeConfigurationMapper;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * This class is internal and is hence not for public use. Its APIs are unstable and can change at
 * any time.
 */
public final class DeclarativeConfigurationMapperUtil {

  // Tracks the ComponentLoader of an in-progress conversion so nested conversions triggered while
  // the mapper is deserializing the model resolve the same mapper.
  private static final ThreadLocal<ComponentLoader> CURRENT_COMPONENT_LOADER = new ThreadLocal<>();

  private DeclarativeConfigurationMapperUtil() {}

  /**
   * Convert a value to an instance of {@code targetType} using the selected mapper.
   *
   * @param value the value to convert
   * @param targetType the target type
   * @param <T> the target type
   * @return the converted value
   */
  public static <T> T convert(Object value, Class<T> targetType) {
    ComponentLoader componentLoader = CURRENT_COMPONENT_LOADER.get();
    DeclarativeConfigurationMapper mapper =
        componentLoader == null
            ? DeclarativeConfigProviderLoader.getMapper()
            : DeclarativeConfigProviderLoader.getMapper(componentLoader);
    return convert(value, targetType, mapper);
  }

  /**
   * Convert a value to an instance of {@code targetType} using the mapper resolved with {@code
   * componentLoader}.
   *
   * @param value the value to convert
   * @param targetType the target type
   * @param componentLoader the component loader used to resolve the mapper
   * @param <T> the target type
   * @return the converted value
   */
  public static <T> T convert(Object value, Class<T> targetType, ComponentLoader componentLoader) {
    requireNonNull(componentLoader, "componentLoader");
    ComponentLoader previous = CURRENT_COMPONENT_LOADER.get();
    CURRENT_COMPONENT_LOADER.set(componentLoader);
    try {
      return convert(value, targetType, DeclarativeConfigProviderLoader.getMapper(componentLoader));
    } finally {
      restoreComponentLoader(previous);
    }
  }

  private static <T> T convert(
      Object value, Class<T> targetType, DeclarativeConfigurationMapper mapper) {
    try {
      return mapper.convert(value, targetType);
    } catch (DeclarativeConfigException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new DeclarativeConfigException("Unable to convert value to " + targetType, e);
    }
  }

  /**
   * Convert a model or parsed configuration value to a generic map using the selected mapper.
   *
   * @param value the value to convert
   * @return the converted map, or null if the mapper returns null
   */
  @Nullable
  public static Map<String, Object> toMap(Object value) {
    ComponentLoader componentLoader = CURRENT_COMPONENT_LOADER.get();
    DeclarativeConfigurationMapper mapper =
        componentLoader == null
            ? DeclarativeConfigProviderLoader.getMapper()
            : DeclarativeConfigProviderLoader.getMapper(componentLoader);
    return toMap(value, mapper);
  }

  /**
   * Convert a model or parsed configuration value to a generic map using the mapper resolved with
   * {@code componentLoader}.
   *
   * @param value the value to convert
   * @param componentLoader the component loader used to resolve the mapper
   * @return the converted map, or null if the mapper returns null
   */
  @Nullable
  public static Map<String, Object> toMap(Object value, ComponentLoader componentLoader) {
    requireNonNull(componentLoader, "componentLoader");
    ComponentLoader previous = CURRENT_COMPONENT_LOADER.get();
    CURRENT_COMPONENT_LOADER.set(componentLoader);
    try {
      return toMap(value, DeclarativeConfigProviderLoader.getMapper(componentLoader));
    } finally {
      restoreComponentLoader(previous);
    }
  }

  @Nullable
  private static Map<String, Object> toMap(Object value, DeclarativeConfigurationMapper mapper) {
    try {
      return mapper.toMap(value);
    } catch (DeclarativeConfigException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new DeclarativeConfigException("Unable to convert value to a map", e);
    }
  }

  private static void restoreComponentLoader(@Nullable ComponentLoader previous) {
    if (previous == null) {
      CURRENT_COMPONENT_LOADER.remove();
    } else {
      CURRENT_COMPONENT_LOADER.set(previous);
    }
  }
}
