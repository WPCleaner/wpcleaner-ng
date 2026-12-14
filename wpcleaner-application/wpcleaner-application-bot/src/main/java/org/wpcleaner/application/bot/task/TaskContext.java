package org.wpcleaner.application.bot.task;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.application.bot.script.BotTask;

public record TaskContext(
    WikiDefinition wiki,
    Path contentFolder,
    Path outputFolder,
    Set<Class<? extends BotTask>> startedTaskTypes,
    Set<Integer> additionalAlgorithms) {

  public TaskContext(final WikiDefinition wiki, final Path contentFolder, final Path outputFolder) {
    this(wiki, contentFolder, outputFolder, new HashSet<>(), new HashSet<>());
  }

  @Override
  public Set<Integer> additionalAlgorithms() {
    return Set.copyOf(additionalAlgorithms);
  }

  public void replaceAdditionalAlgorithms(final Set<Integer> algorithms) {
    additionalAlgorithms.clear();
    additionalAlgorithms.addAll(algorithms);
  }

  public boolean startFirstTaskOfType(final Class<? extends BotTask> taskType) {
    return startedTaskTypes.add(taskType);
  }
}
