package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

public record FixChanges(
    List<Integer> algorithms, List<Integer> additionalAlgorithms, boolean formatting) {

  public FixChanges {
    algorithms = List.copyOf(algorithms);
    additionalAlgorithms = List.copyOf(additionalAlgorithms);
  }

  @JsonCreator
  public static FixChanges create(
      @JsonProperty("algorithms") @Nullable final List<Integer> algorithms,
      @JsonProperty("additionalAlgorithms") @Nullable final List<Integer> additionalAlgorithms,
      @JsonProperty("formatting") @Nullable final Boolean formatting) {
    return new FixChanges(
        Objects.requireNonNull(algorithms, "Missing algorithms in fix changes"),
        Objects.requireNonNullElseGet(additionalAlgorithms, List::of),
        !Boolean.FALSE.equals(formatting));
  }
}
