/*
 * Copyright The OpenTelemetry Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package io.opentelemetry.sdk.autoconfigure.declarativeconfig.model.internal;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import javax.annotation.Generated;
import javax.annotation.Nullable;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({})
@Generated("io.opentelemetry.gradle.DeclarativeConfigPojoGenerator")
public class ExperimentalEventToSpanEventBridgeLogRecordProcessorModel {

  @JsonIgnore private String path = "";

  /**
   * The path of this object in the configuration document, e.g. {@code
   * .tracer_provider.processors[0]}.
   */
  @JsonIgnore
  public String getPath() {
    return path;
  }

  @JsonIgnore
  public ExperimentalEventToSpanEventBridgeLogRecordProcessorModel setPath(String path) {
    this.path = path;
    return this;
  }

  @Override
  public String toString() {
    return "ExperimentalEventToSpanEventBridgeLogRecordProcessorModel{}";
  }

  @Override
  public int hashCode() {
    int h = 1;
    return h;
  }

  @Override
  public boolean equals(@Nullable Object o) {
    if (o == this) {
      return true;
    }
    if (o instanceof ExperimentalEventToSpanEventBridgeLogRecordProcessorModel) {
      ExperimentalEventToSpanEventBridgeLogRecordProcessorModel that =
          (ExperimentalEventToSpanEventBridgeLogRecordProcessorModel) o;
      return true;
    }
    return false;
  }
}
