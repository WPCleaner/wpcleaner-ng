package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Set;

public record AdditionalAlgorithmsTask(Set<Integer> algorithms) implements BotTask {

  public static final String TYPE = "additionalAlgorithms";

  @JsonCreator
  public AdditionalAlgorithmsTask(
      @JsonProperty(value = "algorithms", required = true) final Set<Integer> algorithms) {
    this.algorithms = Set.copyOf(algorithms);
  }
}
