/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.metrics;

import static io.opentelemetry.api.common.AttributeKey.stringKey;
import static org.assertj.core.api.Assertions.assertThat;

import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.DoubleHistogram;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.metrics.Meter;
import io.opentelemetry.sdk.common.Clock;
import io.opentelemetry.sdk.common.internal.RandomSupplier;
import io.opentelemetry.sdk.metrics.data.LongExemplarData;
import io.opentelemetry.sdk.metrics.data.LongPointData;
import io.opentelemetry.sdk.metrics.data.MetricData;
import io.opentelemetry.sdk.metrics.internal.SdkMeterProviderUtil;
import io.opentelemetry.sdk.metrics.internal.exemplar.ExemplarReservoirFactory;
import io.opentelemetry.sdk.testing.exporter.InMemoryMetricReader;
import java.util.Collection;
import org.junit.jupiter.api.Test;

class ViewExemplarReservoirTest {

  private static final Attributes ATTRIBUTES = Attributes.of(stringKey("key"), "value");

  @Test
  void setExemplarReservoir_usesCustomFactoryForMatchingInstrument() {
    InMemoryMetricReader reader = InMemoryMetricReader.create();
    ViewBuilder viewBuilder = View.builder();
    SdkMeterProviderUtil.setExemplarReservoir(viewBuilder, fixedSizeReservoir(1));
    SdkMeterProvider provider =
        SdkMeterProvider.builder()
            .setExemplarFilter(ExemplarFilter.alwaysOn())
            .registerView(
                InstrumentSelector.builder().setName("viewed.counter").build(), viewBuilder.build())
            .registerMetricReader(reader)
            .build();
    Meter meter = provider.get("test");

    LongCounter viewed = meter.counterBuilder("viewed.counter").build();
    viewed.add(42, ATTRIBUTES);
    LongCounter other = meter.counterBuilder("other.counter").build();
    other.add(7, ATTRIBUTES);

    Collection<MetricData> metrics = reader.collectAllMetrics();
    LongPointData viewedPoint = longPoint(metrics, "viewed.counter");
    assertThat(viewedPoint.getExemplars()).hasSize(1);
    LongExemplarData viewedExemplar = viewedPoint.getExemplars().iterator().next();
    assertThat(viewedExemplar.getValue()).isEqualTo(42);
    assertThat(viewedExemplar.getFilteredAttributes()).isEqualTo(Attributes.empty());

    LongPointData otherPoint = longPoint(metrics, "other.counter");
    assertThat(otherPoint.getExemplars()).hasSize(1);
    assertThat(otherPoint.getExemplars().iterator().next().getValue()).isEqualTo(7);
  }

  @Test
  void setExemplarReservoir_noSamplesOverridesDefault() {
    InMemoryMetricReader reader = InMemoryMetricReader.create();
    ViewBuilder viewBuilder = View.builder();
    SdkMeterProviderUtil.setExemplarReservoir(viewBuilder, ExemplarReservoirFactory.noSamples());
    SdkMeterProvider provider =
        SdkMeterProvider.builder()
            .setExemplarFilter(ExemplarFilter.alwaysOn())
            .registerView(
                InstrumentSelector.builder().setName("viewed.counter").build(), viewBuilder.build())
            .registerMetricReader(reader)
            .build();
    Meter meter = provider.get("test");

    meter.counterBuilder("viewed.counter").build().add(1, ATTRIBUTES);
    meter.counterBuilder("other.counter").build().add(1, ATTRIBUTES);

    Collection<MetricData> metrics = reader.collectAllMetrics();
    assertThat(longPoint(metrics, "viewed.counter").getExemplars()).isEmpty();
    assertThat(longPoint(metrics, "other.counter").getExemplars()).isNotEmpty();
  }

  @Test
  void setExemplarReservoir_respectsExemplarFilter() {
    InMemoryMetricReader reader = InMemoryMetricReader.create();
    ViewBuilder viewBuilder = View.builder();
    SdkMeterProviderUtil.setExemplarReservoir(viewBuilder, fixedSizeReservoir(1));
    SdkMeterProvider provider =
        SdkMeterProvider.builder()
            .setExemplarFilter(ExemplarFilter.alwaysOff())
            .registerView(
                InstrumentSelector.builder().setName("viewed.counter").build(), viewBuilder.build())
            .registerMetricReader(reader)
            .build();
    Meter meter = provider.get("test");

    meter.counterBuilder("viewed.counter").build().add(1, ATTRIBUTES);

    assertThat(longPoint(reader.collectAllMetrics(), "viewed.counter").getExemplars()).isEmpty();
  }

  @Test
  void setExemplarReservoir_doubleInstrument() {
    InMemoryMetricReader reader = InMemoryMetricReader.create();
    ViewBuilder viewBuilder = View.builder();
    SdkMeterProviderUtil.setExemplarReservoir(viewBuilder, fixedSizeReservoir(1));
    SdkMeterProvider provider =
        SdkMeterProvider.builder()
            .setExemplarFilter(ExemplarFilter.alwaysOn())
            .registerView(
                InstrumentSelector.builder().setName("viewed.histogram").build(),
                viewBuilder.build())
            .registerMetricReader(reader)
            .build();
    Meter meter = provider.get("test");

    DoubleHistogram histogram = meter.histogramBuilder("viewed.histogram").build();
    histogram.record(1.5, ATTRIBUTES);

    Collection<MetricData> metrics = reader.collectAllMetrics();
    MetricData metric =
        metrics.stream()
            .filter(m -> m.getName().equals("viewed.histogram"))
            .findFirst()
            .orElseThrow(AssertionError::new);
    assertThat(metric.getHistogramData().getPoints())
        .singleElement()
        .satisfies(point -> {
          assertThat(point.getExemplars()).hasSize(1);
          assertThat(point.getExemplars().iterator().next().getValue()).isEqualTo(1.5);
        });
  }

  private static ExemplarReservoirFactory fixedSizeReservoir(int size) {
    return ExemplarReservoirFactory.fixedSizeReservoir(
        Clock.getDefault(), size, RandomSupplier.platformDefault());
  }

  private static LongPointData longPoint(Collection<MetricData> metrics, String name) {
    MetricData metric =
        metrics.stream()
            .filter(m -> m.getName().equals(name))
            .findFirst()
            .orElseThrow(AssertionError::new);
    return metric.getLongSumData().getPoints().iterator().next();
  }
}
