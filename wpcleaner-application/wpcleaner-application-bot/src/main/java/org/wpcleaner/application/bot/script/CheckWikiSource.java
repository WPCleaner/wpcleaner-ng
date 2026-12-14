package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record CheckWikiSource(List<Integer> algorithms) implements PageSource {

  public static final String TYPE = "checkWiki";

  @JsonCreator
  public CheckWikiSource(
      @JsonProperty(value = "algorithms", required = true) final List<Integer> algorithms) {
    this.algorithms = List.copyOf(algorithms);
  }
}
