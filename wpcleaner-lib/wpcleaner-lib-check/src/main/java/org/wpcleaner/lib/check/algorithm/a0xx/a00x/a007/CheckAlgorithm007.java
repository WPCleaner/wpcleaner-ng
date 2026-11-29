package org.wpcleaner.lib.check.algorithm.a0xx.a00x.a007;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.TableOfContentsEdit;
import org.wpcleaner.lib.check.algorithm.TitleReplacement;

@Component
public class CheckAlgorithm007 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 7;
  private static final int EXPECTED_LEVEL = 2;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(
        TitleReplacement.withLevels(
            GT._T("Decrease the level of all titles"), CheckAlgorithm007::decreaseLevels));
  }

  private static List<Integer> decreaseLevels(final List<TitleElement> titles) {
    final int levelChange =
        Math.max(
            titles.stream().mapToInt(TitleElement::level).min().orElse(EXPECTED_LEVEL)
                - EXPECTED_LEVEL,
            0);
    return titles.stream().map(title -> title.level() - levelChange).toList();
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<TitleElement> titles = analysis.getTitles();
    if (titles.isEmpty() || titles.stream().anyMatch(title -> title.level() <= EXPECTED_LEVEL)) {
      return List.of();
    }
    final TitleElement firstTitle = titles.getFirst();
    final List<Suggestion> suggestions = new ArrayList<>();
    if (titles.size() == 1) {
      suggestions.add(TitleReplacement.withLevel(analysis, firstTitle, EXPECTED_LEVEL));
    }
    suggestions.add(new TableOfContentsEdit());
    return List.of(
        new CheckError(ALGORITHM_NUMBER, firstTitle.begin(), firstTitle.end(), suggestions));
  }
}
