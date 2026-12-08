package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a088;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.function.FunctionElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm088 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 88;
  private static final String DEFAULT_SORT = "defaultsort";
  private static final String SPACE = " ";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() % 2 != 0) {
      return List.of();
    }
    final String text = analysis.getText();
    return analysis.getFunctions().stream()
        .filter(function -> DEFAULT_SORT.equals(function.magicWord()))
        .filter(defaultSort -> defaultSort.parameters().getFirst().value().startsWith(SPACE))
        .map(defaultSort -> createError(text, defaultSort))
        .toList();
  }

  private static CheckError createError(final String text, final FunctionElement defaultSort) {
    final TemplateParameter sortKey = defaultSort.parameters().getFirst();
    final String replacement =
        sortKey.value().isBlank()
            ? ""
            : text.substring(defaultSort.begin(), sortKey.begin())
                + sortKey.value().strip()
                + text.substring(sortKey.end(), defaultSort.end());
    return new CheckError(
        ALGORITHM_NUMBER,
        defaultSort.begin(),
        defaultSort.end(),
        List.of(new Replacement(replacement, true)));
  }
}
