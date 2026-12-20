/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.common.internal;

import static java.util.stream.Collectors.joining;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.netmikey.logunit.api.LogCapturer;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.internal.testing.slf4j.SuppressLogger;
import io.opentelemetry.sdk.common.InstrumentationScopeInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class ComponentRegistryTest {

  private static final String NAME = "test_name";
  private static final String VERSION = "version";
  private static final String SCHEMA_URL = "http://schema.com";
  private static final Attributes ATTRIBUTES = Attributes.builder().put("k1", "v1").build();
  private final ComponentRegistry<TestComponent> registry =
      new ComponentRegistry<>(unused -> new TestComponent());

  @RegisterExtension
  LogCapturer logs = LogCapturer.create().captureForType(ComponentRegistry.class);

  @Test
  @SuppressLogger(ComponentRegistry.class)
  void get_SameInstance() {
    assertThat(registry.get(NAME, null, null, Attributes.empty()))
        .isSameAs(registry.get(NAME, null, null, Attributes.empty()))
        .isSameAs(registry.get(NAME, null, null, Attributes.builder().put("k1", "v2").build()));

    assertThat(registry.get(NAME, VERSION, null, Attributes.empty()))
        .isSameAs(registry.get(NAME, VERSION, null, Attributes.empty()))
        .isSameAs(registry.get(NAME, VERSION, null, Attributes.builder().put("k1", "v2").build()));
    assertThat(registry.get(NAME, null, SCHEMA_URL, Attributes.empty()))
        .isSameAs(registry.get(NAME, null, SCHEMA_URL, Attributes.empty()))
        .isSameAs(
            registry.get(NAME, null, SCHEMA_URL, Attributes.builder().put("k1", "v2").build()));
    assertThat(registry.get(NAME, VERSION, SCHEMA_URL, Attributes.empty()))
        .isSameAs(registry.get(NAME, VERSION, SCHEMA_URL, Attributes.empty()))
        .isSameAs(
            registry.get(NAME, VERSION, SCHEMA_URL, Attributes.builder().put("k1", "v2").build()));
  }

  @Test
  void get_DifferentInstance() {
    assertThat(registry.get(NAME, VERSION, SCHEMA_URL, ATTRIBUTES))
        .isNotSameAs(registry.get(NAME + "_1", VERSION, SCHEMA_URL, ATTRIBUTES))
        .isNotSameAs(registry.get(NAME, VERSION + "_1", SCHEMA_URL, ATTRIBUTES))
        .isNotSameAs(registry.get(NAME, VERSION, SCHEMA_URL + "_1", ATTRIBUTES));

    assertThat(registry.get(NAME, VERSION, null, Attributes.empty()))
        .isNotSameAs(registry.get(NAME, null, null, Attributes.empty()));

    assertThat(registry.get(NAME, null, SCHEMA_URL, Attributes.empty()))
        .isNotSameAs(registry.get(NAME, null, null, Attributes.empty()));
  }

  @Test
  @SuppressLogger(ComponentRegistry.class)
  void get_FirstAttributesWin() {
    AtomicReference<InstrumentationScopeInfo> scopeInfo = new AtomicReference<>();
    ComponentRegistry<TestComponent> registry =
        new ComponentRegistry<>(info -> {
          scopeInfo.set(info);
          return new TestComponent();
        });

    registry.get(NAME, VERSION, SCHEMA_URL, ATTRIBUTES);
    registry.get(NAME, VERSION, SCHEMA_URL, Attributes.builder().put("k1", "v2").build());

    assertThat(scopeInfo.get().getAttributes()).isEqualTo(ATTRIBUTES);
  }

  @Test
  void get_DifferentAttributesLogged() {
    registry.get(NAME, VERSION, SCHEMA_URL, ATTRIBUTES);
    registry.get(NAME, VERSION, SCHEMA_URL, Attributes.builder().put("k1", "v2").build());

    assertThat(logs.getEvents()).hasSize(1);
    assertThat(logs.getEvents().get(0).getMessage())
        .contains("already exists with attributes")
        .contains(NAME)
        .contains(VERSION)
        .contains(SCHEMA_URL);
  }

  @Test
  void get_SameOrEmptyAttributesNotLogged() {
    registry.get(NAME, VERSION, SCHEMA_URL, ATTRIBUTES);
    // Identical attributes discard nothing.
    registry.get(NAME, VERSION, SCHEMA_URL, ATTRIBUTES);
    registry.get(NAME, VERSION, SCHEMA_URL, Attributes.builder().put("k1", "v1").build());
    // A caller which requested no attributes has nothing discarded.
    registry.get(NAME, VERSION, SCHEMA_URL, Attributes.empty());
    // Scopes which have no attributes at all.
    registry.get(NAME + "_1", null, null, Attributes.empty());
    registry.get(NAME + "_1", null, null, Attributes.empty());

    assertThat(logs.getEvents()).isEmpty();
  }

  @Test
  @SuppressWarnings("ReturnValueIgnored")
  void getComponents_HighConcurrency() throws ExecutionException, InterruptedException {
    List<Future<?>> futures = new ArrayList<>();
    Random random = new Random();
    int concurrency = 2;
    ExecutorService executor = Executors.newFixedThreadPool(concurrency);

    try {
      for (int i = 0; i < 100; i++) {
        futures.add(
            executor.submit(() -> {
              String name =
                  IntStream.range(0, 20)
                      .mapToObj(unused -> String.valueOf((char) random.nextInt(26)))
                      .collect(joining());
              registry.get(name, null, null, Attributes.empty());
            }));
        futures.add(
            executor.submit(() -> registry.getComponents().forEach(TestComponent::hashCode)));
      }

      for (Future<?> future : futures) {
        future.get();
      }
    } finally {
      executor.shutdown();
    }
  }

  private static final class TestComponent {}
}
