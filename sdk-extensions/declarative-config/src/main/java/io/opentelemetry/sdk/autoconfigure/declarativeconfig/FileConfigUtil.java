/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.autoconfigure.declarativeconfig;

import static java.util.stream.Collectors.joining;

import io.opentelemetry.api.config.DeclarativeConfigException;
import io.opentelemetry.api.config.DeclarativeConfigProperties;
import io.opentelemetry.sdk.autoconfigure.declarativeconfig.internal.DeclarativeConfigModelPaths;
import java.util.Set;
import javax.annotation.Nullable;

final class FileConfigUtil {

  private FileConfigUtil() {}

  static <T> T requireNonNull(@Nullable T object, String description) {
    if (object == null) {
      throw new DeclarativeConfigException(description + " is required but is null");
    }
    return object;
  }

  static <T> T requireNonNull(
      @Nullable T object, String description, @Nullable Object parent, String propertyName) {
    if (object == null) {
      String parentPath = DeclarativeConfigModelPaths.getPath(parent);
      String message =
          parentPath.isEmpty()
              ? description + " is required but is null"
              : parentPath + "." + propertyName + " is required but is null";
      throw new DeclarativeConfigException(message);
    }
    return object;
  }

  static String withPath(@Nullable Object model, String message) {
    String path = DeclarativeConfigModelPaths.getPath(model);
    return path.isEmpty() ? message : path + " " + message;
  }

  static ConfigKeyValue validateSingleKeyValue(
      DeclarativeConfigContext context, Object model, String resourceName) {
    DeclarativeConfigProperties modelConfigProperties =
        DeclarativeConfiguration.toConfigProperties(model, context);
    Set<String> propertyKeys = modelConfigProperties.getPropertyKeys();
    if (propertyKeys.size() != 1) {
      String suffix =
          propertyKeys.isEmpty()
              ? ""
              : ": " + propertyKeys.stream().collect(joining(",", "[", "]"));
      throw new DeclarativeConfigException(
          withPath(
              model,
              resourceName
                  + " must have exactly one entry but has "
                  + propertyKeys.size()
                  + suffix));
    }
    String key = propertyKeys.iterator().next();
    DeclarativeConfigProperties value = modelConfigProperties.getStructured(key);
    return ConfigKeyValue.of(key, value == null ? DeclarativeConfigProperties.empty() : value);
  }
}
