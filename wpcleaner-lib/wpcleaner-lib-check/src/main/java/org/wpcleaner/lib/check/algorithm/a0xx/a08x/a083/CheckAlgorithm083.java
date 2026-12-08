package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a083;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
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
public class CheckAlgorithm083 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 83;
  private static final int MIN_REPORTED_LEVEL = 3;
  private static final Set<Integer> AUTOMATIC_NAMESPACES =
      Set.of(CommonNamespaces.MAIN.id, CommonNamespaces.FILE.id);

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(
        TitleReplacement.withLevels(
            GT._T("Decrease the level of titles before the first title of a lower level"),
            CheckAlgorithm083::decreaseLevels));
  }

  private static List<Integer> decreaseLevels(final List<TitleElement> titles) {
    final int lowerTitleIndex = findLowerTitleIndex(titles);
    if (lowerTitleIndex < 0) {
      return titles.stream().map(TitleElement::level).toList();
    }
    final int levelChange = titles.getFirst().level() - titles.get(lowerTitleIndex).level();
    return IntStream.range(0, titles.size())
        .mapToObj(
            index ->
                index < lowerTitleIndex
                    ? titles.get(index).level() - levelChange
                    : titles.get(index).level())
        .toList();
  }

  private static int findLowerTitleIndex(final List<TitleElement> titles) {
    if (titles.isEmpty() || titles.getFirst().level() < MIN_REPORTED_LEVEL) {
      return -1;
    }
    final int firstLevel = titles.getFirst().level();
    return IntStream.range(1, titles.size())
        .filter(index -> titles.get(index).level() < firstLevel)
        .findFirst()
        .orElse(-1);
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<TitleElement> titles = analysis.getTitles();
    final int lowerTitleIndex = findLowerTitleIndex(titles);
    if (lowerTitleIndex < 0) {
      return List.of();
    }
    final TitleElement firstTitle = titles.getFirst();
    final TitleElement lowerTitle = titles.get(lowerTitleIndex);
    final boolean onlyFirstTitleWrong = lowerTitleIndex == 1;
    final TitleElement reportedTitle = onlyFirstTitleWrong ? firstTitle : lowerTitle;
    final List<Suggestion> suggestions = new ArrayList<>();
    if (onlyFirstTitleWrong) {
      suggestions.add(createReplacement(analysis, firstTitle, lowerTitle));
    }
    suggestions.add(new TableOfContentsEdit());
    return List.of(
        new CheckError(ALGORITHM_NUMBER, reportedTitle.begin(), reportedTitle.end(), suggestions));
  }

  private static Replacement createReplacement(
      final PageAnalysis analysis, final TitleElement firstTitle, final TitleElement lowerTitle) {
    final Replacement replacement =
        TitleReplacement.withLevel(analysis, firstTitle, lowerTitle.level());
    return new Replacement(
        replacement.text(),
        replacement.automatic()
            && TitleReplacement.isReliable(analysis, lowerTitle)
            && AUTOMATIC_NAMESPACES.contains(analysis.getPageTitle().namespace()));
  }
}
