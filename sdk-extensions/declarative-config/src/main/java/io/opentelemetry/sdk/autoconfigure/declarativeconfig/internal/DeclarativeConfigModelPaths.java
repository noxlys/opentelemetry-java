/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.autoconfigure.declarativeconfig.internal;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * Populates and reads document paths on declarative configuration model objects.
 *
 * <p>This class is internal and is hence not for public use. Its APIs are unstable and can change
 * at any time.
 */
public final class DeclarativeConfigModelPaths {

  private static final String MODEL_PACKAGE =
      "io.opentelemetry.sdk.autoconfigure.declarativeconfig.model";

  private DeclarativeConfigModelPaths() {}

  /** Populate the document path metadata on {@code model} and all nested model objects. */
  public static void populatePaths(@Nullable Object model) {
    populatePaths(model, "");
  }

  /** Populate the document path metadata on {@code model} relative to {@code basePath}. */
  public static void populatePaths(@Nullable Object model, String basePath) {
    if (model == null || !isModel(model)) {
      return;
    }
    setPath(model, basePath);
    for (Method method : model.getClass().getMethods()) {
      if (method.getParameterTypes().length != 0) {
        continue;
      }
      JsonProperty jsonProperty = method.getAnnotation(JsonProperty.class);
      if (jsonProperty != null && !jsonProperty.value().isEmpty()) {
        Object value = invoke(method, model);
        if (value != null) {
          populateChild(value, childPath(basePath, jsonProperty.value()));
        }
        continue;
      }
      if (method.isAnnotationPresent(JsonAnyGetter.class)) {
        Object value = invoke(method, model);
        if (value instanceof Map) {
          for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
            if (entry.getKey() instanceof String && entry.getValue() != null) {
              populateChild(entry.getValue(), childPath(basePath, (String) entry.getKey()));
            }
          }
        }
      }
    }
  }

  /**
   * Returns the document path of {@code model}, or an empty string if {@code model} is not a model
   * object or has no path metadata.
   */
  public static String getPath(@Nullable Object model) {
    if (model == null || !isModel(model)) {
      return "";
    }
    try {
      Method method = model.getClass().getMethod("getPath");
      Object result = method.invoke(model);
      return result instanceof String ? (String) result : "";
    } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
      return "";
    }
  }

  private static void populateChild(Object value, String path) {
    if (value instanceof List) {
      List<?> list = (List<?>) value;
      for (int i = 0; i < list.size(); i++) {
        Object item = list.get(i);
        if (item != null) {
          populateChild(item, path + "[" + i + "]");
        }
      }
      return;
    }
    if (value instanceof Map) {
      for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
        if (entry.getKey() instanceof String && entry.getValue() != null) {
          populateChild(entry.getValue(), childPath(path, (String) entry.getKey()));
        }
      }
      return;
    }
    populatePaths(value, path);
  }

  private static String childPath(String parentPath, String key) {
    return parentPath.isEmpty() ? "." + key : parentPath + "." + key;
  }

  private static boolean isModel(Object model) {
    Class<?> clazz = model.getClass();
    return !clazz.isEnum() && clazz.getName().startsWith(MODEL_PACKAGE);
  }

  private static void setPath(Object model, String path) {
    try {
      Method method = model.getClass().getMethod("setPath", String.class);
      method.invoke(model, path);
    } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
      throw new IllegalStateException("Error setting path on " + model.getClass().getName(), e);
    }
  }

  private static Object invoke(Method method, Object model) {
    try {
      return method.invoke(model);
    } catch (IllegalAccessException | InvocationTargetException e) {
      throw new IllegalStateException(
          "Error reading " + method.getName() + " on " + model.getClass().getName(), e);
    }
  }
}
