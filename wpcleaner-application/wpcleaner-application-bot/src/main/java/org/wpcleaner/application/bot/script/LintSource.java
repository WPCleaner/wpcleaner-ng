package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public record LintSource(String category) implements PageSource {

  public static final String TYPE = "lint";

  @JsonCreator
  public LintSource(@JsonProperty(value = "category", required = true) final String category) {
    this.category = category;
  }
}
