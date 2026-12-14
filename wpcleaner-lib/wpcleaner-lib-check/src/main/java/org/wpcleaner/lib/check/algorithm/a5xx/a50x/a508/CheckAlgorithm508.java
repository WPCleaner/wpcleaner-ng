package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a508;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm508 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 508;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final MissingTemplates missingTemplates = MissingTemplates.of(analysis);
    return analysis.getTemplates().stream()
        .filter(template -> missingTemplates.contains(template.title()))
        .map(
            template ->
                new CheckError(ALGORITHM_NUMBER, template.begin(), template.end(), List.of()))
        .toList();
  }
}
