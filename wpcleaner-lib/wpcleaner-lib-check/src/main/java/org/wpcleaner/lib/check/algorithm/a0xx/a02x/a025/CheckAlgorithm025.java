package org.wpcleaner.lib.check.algorithm.a0xx.a02x.a025;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.TableOfContentsEdit;
import org.wpcleaner.lib.check.algorithm.TitleReplacement;

@Component
public class CheckAlgorithm025 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 25;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(
        TitleReplacement.withLevels(
            GT._T("Fix all skipped title levels"), CheckAlgorithm025::fixSkippedLevels));
  }

  private static List<Integer> fixSkippedLevels(final List<TitleElement> titles) {
    final List<Integer> levels = new ArrayList<>();
    final Deque<Integer> parentIndexes = new ArrayDeque<>();
    for (int index = 0; index < titles.size(); index++) {
      final int level = titles.get(index).level();
      while (!parentIndexes.isEmpty() && titles.get(parentIndexes.peek()).level() >= level) {
        parentIndexes.pop();
      }
      levels.add(parentIndexes.isEmpty() ? level : levels.get(parentIndexes.peek()) + 1);
      parentIndexes.push(index);
    }
    return List.copyOf(levels);
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() % 2 != 0) {
      return List.of();
    }
    final List<TitleElement> titles = analysis.getTitles();
    final List<CheckError> errors = new ArrayList<>();
    for (int titleIndex = 1; titleIndex < titles.size(); titleIndex++) {
      final TitleElement title = titles.get(titleIndex);
      final int expectedLevel = titles.get(titleIndex - 1).level() + 1;
      if (title.level() > expectedLevel) {
        final List<Suggestion> suggestions =
            new ArrayList<>(createReplacements(analysis, titles, titleIndex, expectedLevel));
        suggestions.add(new TableOfContentsEdit());
        errors.add(new CheckError(ALGORITHM_NUMBER, title.begin(), title.end(), suggestions));
      }
    }
    return List.copyOf(errors);
  }

  private static List<Replacement> createReplacements(
      final PageAnalysis analysis,
      final List<TitleElement> titles,
      final int titleIndex,
      final int expectedLevel) {
    final boolean hasSubTitles =
        titleIndex + 1 < titles.size() && titles.get(titleIndex + 1).level() > expectedLevel;
    if (hasSubTitles) {
      return List.of();
    }
    final Replacement replacement =
        TitleReplacement.withLevel(analysis, titles.get(titleIndex), expectedLevel);
    return List.of(
        new Replacement(
            replacement.text(),
            replacement.automatic()
                && analysis.getPageTitle().namespace() == CommonNamespaces.MAIN.id));
  }
}
