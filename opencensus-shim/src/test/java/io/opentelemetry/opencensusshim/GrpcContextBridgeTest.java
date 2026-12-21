/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.opencensusshim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.grpc.Context;
import io.opencensus.trace.Span;
import io.opencensus.trace.Span.Kind;
import io.opencensus.trace.Tracer;
import io.opencensus.trace.Tracing;
import io.opencensus.trace.unsafe.ContextUtils;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import io.opentelemetry.sdk.trace.samplers.Sampler;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@SuppressWarnings("deprecation") // OpenCensus unsafe ContextUtils is how gRPC stores its span.
class GrpcContextBridgeTest {

  private static final SpanExporter spanExporter;
  private static final OpenTelemetry openTelemetry;

  static {
    // Load the OpenCensus shim, registering the gRPC context storage wrapper before the
    // OpenTelemetry context storage is initialized.
    Tracing.getTracer();
    spanExporter = spy(SpanExporter.class);
    openTelemetry =
        OpenTelemetrySdk.builder()
            .setTracerProvider(
                SdkTracerProvider.builder()
                    .setSampler(Sampler.alwaysOn())
                    .addSpanProcessor(SimpleSpanProcessor.create(spanExporter))
                    .build())
            .buildAndRegisterGlobal();
  }

  @Captor private ArgumentCaptor<Collection<SpanData>> spanDataCaptor;

  @BeforeEach
  void setUp() {
    reset(spanExporter);
    when(spanExporter.export(anyList())).thenReturn(CompletableResultCode.ofSuccess());
  }

  @Test
  void grpcContextSpanIsParentOfUserSpans() {
    Tracer ocTracer = Tracing.getTracer();
    Span remoteParent = ocTracer.spanBuilder("remote-parent").startSpan();
    Span serverSpan =
        ocTracer
            .spanBuilderWithRemoteParent("Recv.test.Service.Method", remoteParent.getContext())
            .setSpanKind(Kind.SERVER)
            .startSpan();
    Context grpcContext = ContextUtils.withValue(Context.current(), serverSpan);
    Context previous = grpcContext.attach();
    try {
      assertThat(ocTracer.getCurrentSpan().getContext()).isEqualTo(serverSpan.getContext());

      Span ocChild = ocTracer.spanBuilder("oc-child").startSpan();
      ocChild.end();

      io.opentelemetry.api.trace.Span otelChild =
          openTelemetry.getTracer("test").spanBuilder("otel-child").startSpan();
      otelChild.end();
    } finally {
      grpcContext.detach(previous);
      serverSpan.end();
    }

    verify(spanExporter, times(3)).export(spanDataCaptor.capture());
    List<SpanData> spans =
        spanDataCaptor.getAllValues().stream()
            .flatMap(Collection::stream)
            .collect(Collectors.toList());
    SpanData server = spanNamed(spans, "Recv.test.Service.Method");
    SpanData ocChild = spanNamed(spans, "oc-child");
    SpanData otelChild = spanNamed(spans, "otel-child");

    assertThat(ocChild.getParentSpanId()).isEqualTo(server.getSpanId());
    assertThat(ocChild.getTraceId()).isEqualTo(server.getTraceId());
    assertThat(otelChild.getParentSpanId()).isEqualTo(server.getSpanId());
    assertThat(otelChild.getTraceId()).isEqualTo(server.getTraceId());
  }

  @Test
  void openTelemetrySpanInGrpcContext() {
    Tracer ocTracer = Tracing.getTracer();
    Span serverSpan = ocTracer.spanBuilder("server").startSpan();
    Context grpcContext = ContextUtils.withValue(Context.current(), serverSpan);
    Context previous = grpcContext.attach();
    try {
      io.opentelemetry.api.trace.Span otelChild =
          openTelemetry.getTracer("test").spanBuilder("otel-child").startSpan();
      otelChild.end();
    } finally {
      grpcContext.detach(previous);
      serverSpan.end();
    }

    verify(spanExporter, times(2)).export(spanDataCaptor.capture());
    List<SpanData> spans =
        spanDataCaptor.getAllValues().stream()
            .flatMap(Collection::stream)
            .collect(Collectors.toList());
    SpanData server = spanNamed(spans, "server");
    SpanData otelChild = spanNamed(spans, "otel-child");
    assertThat(otelChild.getParentSpanId()).isEqualTo(server.getSpanId());
  }

  private static SpanData spanNamed(List<SpanData> spans, String name) {
    return spans.stream()
        .filter(span -> span.getName().equals(name))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing span " + name + " in " + spans));
  }
}
