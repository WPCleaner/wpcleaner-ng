package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a552;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

record UnclosedBraces(String text, List<MatchResult> doubleBraces) {

  private static final Pattern DOUBLE_BRACE = Pattern.compile("\\{\\{|}}");
  private static final String OPENING = "{{";
  private static final String CLOSING = "}}";

  UnclosedBraces {
    doubleBraces = List.copyOf(doubleBraces);
  }

  static UnclosedBraces of(final PageAnalysis analysis) {
    final TextExclusions exclusions = TextExclusions.of(analysis);
    return new UnclosedBraces(
        analysis.getText(),
        DOUBLE_BRACE
            .matcher(analysis.getText())
            .results()
            .filter(match -> !exclusions.contains(match.start()))
            .toList());
  }

  boolean areClosedAfter(final Transclusion transclusion) {
    return text.startsWith(CLOSING, transclusion.end()) && isUnclosedBefore(transclusion.begin());
  }

  private boolean isUnclosedBefore(final int index) {
    int depth = 0;
    for (final MatchResult braces : doubleBraces) {
      if (braces.start() >= index) {
        break;
      }
      depth = OPENING.equals(braces.group()) ? depth + 1 : Math.max(0, depth - 1);
    }
    return depth > 0;
  }
}
