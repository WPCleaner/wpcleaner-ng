package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.CheckAlgorithm;

public record FixedPage(
    PageAnalysis analysis,
    List<CheckAlgorithm> fixedAlgorithms,
    List<CheckAlgorithm> fullyFixedAlgorithms) {

  public FixedPage {
    fixedAlgorithms = List.copyOf(fixedAlgorithms);
    fullyFixedAlgorithms = List.copyOf(fullyFixedAlgorithms);
  }
}
