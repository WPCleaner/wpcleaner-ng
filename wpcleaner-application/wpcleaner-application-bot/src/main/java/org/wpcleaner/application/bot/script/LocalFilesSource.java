package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record LocalFilesSource(List<String> files) implements PageSource {

  public static final String TYPE = "localFiles";

  @JsonCreator
  public LocalFilesSource(
      @JsonProperty(value = "files", required = true) final List<String> files) {
    this.files = List.copyOf(files);
  }
}
