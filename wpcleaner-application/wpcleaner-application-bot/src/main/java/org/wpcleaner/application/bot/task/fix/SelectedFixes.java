package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.lib.check.CheckAlgorithm;

public record SelectedFixes(
    List<CheckAlgorithm> algorithms,
    List<CheckAlgorithm> additionalAlgorithms,
    boolean formatting) {

  public SelectedFixes {
    algorithms = List.copyOf(algorithms);
    additionalAlgorithms = List.copyOf(additionalAlgorithms);
  }
}
