/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.opencensusshim;

import io.grpc.Context;
import io.opencensus.trace.unsafe.ContextUtils;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.context.ContextStorage;
import io.opentelemetry.context.Scope;
import javax.annotation.Nullable;

/**
 * Bridges OpenCensus spans stored in {@link Context} by gRPC's {@code grpc-census} instrumentation
 * into the OpenTelemetry {@link io.opentelemetry.context.Context}.
 *
 * <p>gRPC stores the server span in {@link Context} using the deprecated {@link
 * ContextUtils#withValue(Context, io.opencensus.trace.Span)} API instead of going through the
 * OpenCensus {@code ContextManager}. Without this bridge, spans created in user code during a gRPC
 * server call would not see the gRPC server span as their parent.
 */
final class GrpcContextStorage implements ContextStorage {

  static {
    ContextStorage.addWrapper(GrpcContextStorage::new);
  }

  private final ContextStorage delegate;

  private GrpcContextStorage(ContextStorage delegate) {
    this.delegate = delegate;
  }

  /** Forces initialization of this class, registering the context storage wrapper. */
  static void install() {}

  @Override
  public Scope attach(io.opentelemetry.context.Context toAttach) {
    return delegate.attach(toAttach);
  }

  @Nullable
  @Override
  public io.opentelemetry.context.Context current() {
    return withGrpcSpan(delegate.current());
  }

  /**
   * Returns a {@link Context} which includes the OpenCensus span stored in the current {@link
   * io.grpc.Context}, if the given context does not already have a valid OpenTelemetry span.
   */
  @SuppressWarnings("deprecation") // OpenCensus unsafe ContextUtils is how gRPC stores its span.
  @Nullable
  static io.opentelemetry.context.Context withGrpcSpan(
      @Nullable io.opentelemetry.context.Context context) {
    io.opentelemetry.context.Context base =
        context == null ? io.opentelemetry.context.Context.root() : context;
    if (Span.fromContext(base).getSpanContext().isValid()) {
      return context;
    }
    io.opencensus.trace.Span grpcSpan = ContextUtils.getValue(Context.current());
    if (grpcSpan instanceof Span) {
      return base.with((Span) grpcSpan);
    }
    return context;
  }
}
