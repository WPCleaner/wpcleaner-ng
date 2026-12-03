package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a058;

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
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm058 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 58;
  private static final int MIN_UPPER_CASE_COUNT = 10;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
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
    if (text.chars().anyMatch(Character::isLowerCase)
        || text.chars().filter(Character::isUpperCase).count() < MIN_UPPER_CASE_COUNT) {
      return Optional.empty();
    }
    final String fixedTitle = TitleLowerCase.lowerCase(analysis, title);
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            title.begin(),
            title.end(),
            fixedTitle.equals(text)
                ? List.of()
                : List.of(
                    new Replacement(TitleBuilder.from(title.level(), fixedTitle).build(), false))));
  }
}
