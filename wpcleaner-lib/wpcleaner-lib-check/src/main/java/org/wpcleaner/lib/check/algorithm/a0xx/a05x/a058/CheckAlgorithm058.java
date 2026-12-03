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
    final TitleLowerCase titleLowerCase = new TitleLowerCase(analysis);
    return analysis.getTitles().stream()
        .map(title -> analyzeTitle(titleLowerCase, title))
        .flatMap(Optional::stream)
        .toList();
  }

  private static Optional<CheckError> analyzeTitle(
      final TitleLowerCase titleLowerCase, final TitleElement title) {
    final String visibleText = titleLowerCase.visibleText(title);
    if (visibleText.chars().anyMatch(Character::isLowerCase)
        || visibleText.chars().filter(Character::isUpperCase).count() < MIN_UPPER_CASE_COUNT) {
      return Optional.empty();
    }
    final String text = title.title();
    final String fixedTitle = titleLowerCase.lowerCase(title);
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
