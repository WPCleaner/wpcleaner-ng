package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a537;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm537 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 537;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<FormattingElement> unclosedFormattings =
        analysis.getFormattings().stream()
            .filter(formatting -> formatting.closing() == null)
            .toList();
    if (unclosedFormattings.isEmpty()) {
      return List.of();
    }
    return analysis.getTitles().stream()
        .map(title -> toHeading(analysis.getText(), title, unclosedFormattings))
        .filter(Heading::hasUnclosedFormattings)
        .map(Heading::toError)
        .toList();
  }

  private static Heading toHeading(
      final String text,
      final TitleElement title,
      final List<FormattingElement> unclosedFormattings) {
    final int contentBegin = title.begin() + title.level();
    int contentEnd = title.end() - title.level();
    while (contentEnd > contentBegin && Character.isWhitespace(text.charAt(contentEnd - 1))) {
      contentEnd--;
    }
    return new Heading(
        text,
        contentBegin,
        contentEnd,
        unclosedFormattings.stream()
            .filter(formatting -> formatting.opening().isInside(title))
            .toList());
  }
}
