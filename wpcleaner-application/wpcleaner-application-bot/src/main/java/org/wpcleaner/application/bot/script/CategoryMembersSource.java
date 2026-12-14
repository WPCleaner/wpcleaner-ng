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

public record CategoryMembersSource(List<String> categories, int depth) implements PageSource {

  public static final String TYPE = "categoryMembers";
  public static final int DIRECT_MEMBERS = 0;

  public CategoryMembersSource {
    categories = List.copyOf(categories);
  }

  @JsonCreator
  public static CategoryMembersSource create(
      @JsonProperty(value = "categories", required = true) final List<String> categories,
      @JsonProperty("depth") @Nullable final Integer depth) {
    return new CategoryMembersSource(categories, Objects.requireNonNullElse(depth, DIRECT_MEMBERS));
  }
}
