package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.Set;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
  @JsonSubTypes.Type(
      value = ProcessContentCurrentTask.class,
      name = ProcessContentCurrentTask.TYPE),
  @JsonSubTypes.Type(value = FixTask.class, name = FixTask.TYPE),
  @JsonSubTypes.Type(value = AdditionalAlgorithmsTask.class, name = AdditionalAlgorithmsTask.TYPE)
})
public sealed interface BotTask
    permits ProcessContentCurrentTask, FixTask, AdditionalAlgorithmsTask {

  Set<Integer> algorithms();

  default Set<Integer> checkWikiListedAlgorithms() {
    return Set.of();
  }
}
