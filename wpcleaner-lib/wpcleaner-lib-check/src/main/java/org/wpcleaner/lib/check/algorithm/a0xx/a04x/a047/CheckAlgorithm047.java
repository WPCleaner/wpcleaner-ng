package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a047;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.IgnoredAreas;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

@Component
public class CheckAlgorithm047 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 47;
  static final String TEMPLATE_START = "{{";
  static final String TEMPLATE_END = "}}";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final ClosingBraces closingBraces = ClosingBraces.of(analysis, findIgnoredAreas(analysis));
    final List<CheckError> errors = new ArrayList<>();
    int index = text.indexOf(TEMPLATE_END);
    while (index >= 0) {
      if (closingBraces.isClosingElement(index)) {
        index = text.indexOf(TEMPLATE_END, index + 1);
      } else {
        if (!closingBraces.isIgnored(index)) {
          closingBraces.createError(index).ifPresent(errors::add);
        }
        index = text.indexOf(TEMPLATE_END, index + TEMPLATE_END.length());
      }
    }
    return errors;
  }

  private static IgnoredAreas findIgnoredAreas(final PageAnalysis analysis) {
    return new IgnoredAreas(
        TextExclusions.of(analysis),
        Stream.<List<? extends Element>>of(analysis.getCategories(), analysis.getTags())
            .<Element>flatMap(List::stream)
            .toList());
  }
}
