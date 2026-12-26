/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.exporter.otlp.profiles;

import io.opentelemetry.exporter.internal.marshal.MarshalerUtil;
import io.opentelemetry.exporter.internal.marshal.MarshalerWithSize;
import io.opentelemetry.exporter.internal.marshal.Serializer;
import io.opentelemetry.proto.profiles.v1development.internal.Link;
import io.opentelemetry.sdk.profiles.data.LinkData;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

final class LinkMarshaler extends MarshalerWithSize {

  private static final LinkMarshaler[] EMPTY_REPEATED = new LinkMarshaler[0];

  private final String traceId;
  private final String spanId;

  static LinkMarshaler create(LinkData linkData) {
    return new LinkMarshaler(linkData.getTraceId(), linkData.getSpanId());
  }

  static LinkMarshaler[] createRepeated(List<LinkData> items) {
    if (items.isEmpty()) {
      return EMPTY_REPEATED;
    }

    LinkMarshaler[] linkMarshalers = new LinkMarshaler[items.size()];
    items.forEach(
        new Consumer<LinkData>() {
          int index = 0;

          @Override
          public void accept(LinkData linkData) {
            linkMarshalers[index++] = LinkMarshaler.create(linkData);
          }
        });
    return linkMarshalers;
  }

  private LinkMarshaler(String traceId, String spanId) {
    super(calculateSize(traceId, spanId));
    this.traceId = traceId;
    this.spanId = spanId;
  }

  @Override
  protected void writeTo(Serializer output) throws IOException {
    output.serializeTraceId(Link.TRACE_ID, traceId);
    output.serializeSpanId(Link.SPAN_ID, spanId);
  }

  private static int calculateSize(String traceId, String spanId) {
    int size = 0;
    size += MarshalerUtil.sizeTraceId(Link.TRACE_ID, traceId);
    size += MarshalerUtil.sizeSpanId(Link.SPAN_ID, spanId);
    return size;
  }
}
