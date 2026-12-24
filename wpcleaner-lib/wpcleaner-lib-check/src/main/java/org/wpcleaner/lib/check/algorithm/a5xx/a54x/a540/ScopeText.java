package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a540;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.regex.Pattern;
import org.wpcleaner.api.analysis.PageAnalysis;

record ScopeText(PageAnalysis analysis, Scope scope, UnclosedQuotes quotes) {

  private static final Pattern AMBIGUOUS_QUOTE =
      Pattern.compile("[\"“”]|(?<!')'(?!')(?:(?<!\\p{L}')|(?!\\p{L}))");

  boolean isUnambiguous() {
    return isOnlyFormatting() && !hasAmbiguousQuote();
  }

  private boolean isOnlyFormatting() {
    return analysis.getFormattings().stream()
        .filter(formatting -> formatting.opening().isInside(scope))
        .allMatch(formatting -> formatting.opening().isInside(quotes));
  }

  private boolean hasAmbiguousQuote() {
    final String text = analysis.getText();
    final String otherText =
        text.substring(scope.begin(), quotes.begin())
            + ' '
            + text.substring(quotes.end(), scope.end());
    return AMBIGUOUS_QUOTE.matcher(otherText).find();
  }
}
