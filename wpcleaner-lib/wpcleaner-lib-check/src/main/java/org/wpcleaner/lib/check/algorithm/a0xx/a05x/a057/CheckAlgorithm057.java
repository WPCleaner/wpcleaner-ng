package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a057;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.title.TitleBuilder;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.TitleReplacement;

@Component
public class CheckAlgorithm057 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 57;
  private static final char COLON = ':';
  private static final int MIN_AUTOMATIC_LENGTH = 3;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(GlobalFix.firstReplacements(GT._T("Fix all titles"), this::analyze));
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() % 2 != 0) {
      return List.of();
    }
    return analysis.getTitles().stream()
        .map(title -> analyzeTitle(analysis, title))
        .flatMap(Optional::stream)
        .toList();
  }

  private static Optional<CheckError> analyzeTitle(
      final PageAnalysis analysis, final TitleElement title) {
    final String text = title.title();
    if (text.isEmpty() || text.charAt(text.length() - 1) != COLON) {
      return Optional.empty();
    }
    final String fixedTitle = removeTrailingColons(text);
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            title.begin(),
            title.end(),
            List.of(
                new Replacement(
                    TitleBuilder.from(title.level(), fixedTitle).build(),
                    fixedTitle.length() >= MIN_AUTOMATIC_LENGTH
                        && TitleReplacement.isReliable(analysis, title)))));
  }

  private static String removeTrailingColons(final String text) {
    int end = text.length();
    while (end > 0
        && (text.charAt(end - 1) == COLON || Character.isWhitespace(text.charAt(end - 1)))) {
      end--;
    }
    return text.substring(0, end);
  }
}
