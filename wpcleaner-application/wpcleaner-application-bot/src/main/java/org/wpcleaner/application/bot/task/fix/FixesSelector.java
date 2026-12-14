package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.wpcleaner.application.bot.script.FixTask;
import org.wpcleaner.application.bot.task.TaskContext;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckAlgorithmRegistry;

@Service
public class FixesSelector {

  private final CheckAlgorithmRegistry algorithmRegistry;

  public FixesSelector(final CheckAlgorithmRegistry algorithmRegistry) {
    this.algorithmRegistry = algorithmRegistry;
  }

  public SelectedFixes selectFixes(final FixTask task, final TaskContext context) {
    final List<Integer> additionalAlgorithms =
        Stream.concat(
                task.changes().additionalAlgorithms().stream(),
                context.additionalAlgorithms().stream().sorted())
            .distinct()
            .toList();
    return new SelectedFixes(
        findAlgorithms(task.changes().algorithms()),
        findAlgorithms(additionalAlgorithms),
        task.changes().formatting());
  }

  private List<CheckAlgorithm> findAlgorithms(final List<Integer> numbers) {
    return numbers.stream()
        .map(
            number ->
                algorithmRegistry
                    .findAlgorithm(number)
                    .orElseThrow(
                        () ->
                            new IllegalArgumentException("Unknown algorithm %d".formatted(number))))
        .toList();
  }
}
