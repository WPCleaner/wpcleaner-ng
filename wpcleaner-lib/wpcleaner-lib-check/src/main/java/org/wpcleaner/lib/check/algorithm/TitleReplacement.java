package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.function.Function;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.title.TitleBuilder;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;

public final class TitleReplacement {

  private static final char EQUAL = '=';

  private TitleReplacement() {}

  public static Replacement withLevel(
      final PageAnalysis analysis, final TitleElement title, final int level) {
    return new Replacement(
        TitleBuilder.from(level, title.title()).build(), isReliable(analysis, title));
  }

  public static GlobalFix withLevels(
      final String label, final Function<List<TitleElement>, List<Integer>> levels) {
    return new GlobalFix(
        label,
        analysis ->
            replaceLevels(
                analysis.getText(), analysis.getTitles(), levels.apply(analysis.getTitles())));
  }

  private static String replaceLevels(
      final String text, final List<TitleElement> titles, final List<Integer> levels) {
    final StringBuilder fixedText = new StringBuilder(text);
    for (int index = titles.size() - 1; index >= 0; index--) {
      final TitleElement title = titles.get(index);
      final int level = levels.get(index);
      if (level != title.level()) {
        fixedText.replace(
            title.begin(), title.end(), TitleBuilder.from(level, title.title()).build());
      }
    }
    return fixedText.toString();
  }

  public static boolean isReliable(final PageAnalysis analysis, final TitleElement title) {
    return isCoherent(analysis.getText(), title)
        && !title.isInsideOne(analysis.getTemplates())
        && analysis.getIncludeAreas().isEmpty();
  }

  private static boolean isCoherent(final String text, final TitleElement title) {
    final int length = title.end() - title.begin();
    int firstLevel = 0;
    while (firstLevel < length && text.charAt(title.begin() + firstLevel) == EQUAL) {
      firstLevel++;
    }
    int secondLevel = 0;
    while (secondLevel < length && text.charAt(title.end() - secondLevel - 1) == EQUAL) {
      secondLevel++;
    }
    return firstLevel == title.level() && secondLevel == title.level();
  }
}
