package org.wpcleaner.api.api.query.prop.templates;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public record Template(
    boolean missing, @Nullable Integer ns, @Nullable Integer pageId, @Nullable String title) {
  @JsonCreator
  public Template(
      @JsonProperty("missing") @Nullable final String missing,
      @JsonProperty("ns") @Nullable final Integer ns,
      @JsonProperty("pageid") @Nullable final Integer pageId,
      @JsonProperty("title") @Nullable final String title) {
    this(Objects.nonNull(missing), ns, pageId, title);
  }
}
