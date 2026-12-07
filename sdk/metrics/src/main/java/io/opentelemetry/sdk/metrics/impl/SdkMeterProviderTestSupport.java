/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.metrics.impl;

import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * This class is not intended for use by application developers. Its API is stable and will not be
 * changed or removed in a backwards-incompatible manner.
 */
public final class SdkMeterProviderTestSupport {

  /** Clears all registered metric instruments from the provider for testing. */
  public static void resetForTest(SdkMeterProvider meterProvider) {
    try {
      Method method = SdkMeterProvider.class.getDeclaredMethod("resetForTest");
      method.setAccessible(true);
      method.invoke(meterProvider);
    } catch (NoSuchMethodException | InvocationTargetException | IllegalAccessException e) {
      throw new IllegalStateException("Error calling resetForTest on SdkMeterProvider", e);
    }
  }

  private SdkMeterProviderTestSupport() {}
}
