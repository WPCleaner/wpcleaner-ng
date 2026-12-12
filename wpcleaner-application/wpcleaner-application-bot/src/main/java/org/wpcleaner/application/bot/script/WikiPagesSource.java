package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record WikiPagesSource(List<String> pages) implements PageSource {

  public static final String TYPE = "wikiPages";

  @JsonCreator
  public WikiPagesSource(@JsonProperty(value = "pages", required = true) final List<String> pages) {
    this.pages = List.copyOf(pages);
  }
}
