package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public record AbuseFilterSource(int abuseFilter, int maxEntries) implements PageSource {

  public static final String TYPE = "abuseFilter";
  public static final int DEFAULT_MAX_ENTRIES = 500;

  @JsonCreator
  public static AbuseFilterSource create(
      @JsonProperty(value = "abuseFilter", required = true) final int abuseFilter,
      @JsonProperty("maxEntries") @Nullable final Integer maxEntries) {
    return new AbuseFilterSource(
        abuseFilter, Objects.requireNonNullElse(maxEntries, DEFAULT_MAX_ENTRIES));
  }
}
