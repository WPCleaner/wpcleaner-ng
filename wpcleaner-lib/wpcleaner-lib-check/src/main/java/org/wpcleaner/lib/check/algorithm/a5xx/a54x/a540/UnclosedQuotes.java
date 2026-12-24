package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a540;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.formatting.FormattingElement;

record UnclosedQuotes(int begin, int end, int lineEnd) implements Element {

  static List<UnclosedQuotes> list(final PageAnalysis analysis) {
    final List<UnclosedQuotes> unclosedQuotes = new ArrayList<>();
    for (final FormattingElement formatting : analysis.getFormattings()) {
      if (formatting.closing() == null) {
        final UnclosedQuotes quotes =
            new UnclosedQuotes(formatting.begin(), formatting.opening().end(), formatting.end());
        if (!unclosedQuotes.isEmpty() && unclosedQuotes.getLast().end() == quotes.begin()) {
          unclosedQuotes.add(unclosedQuotes.removeLast().mergedWith(quotes));
        } else {
          unclosedQuotes.add(quotes);
        }
      }
    }
    return List.copyOf(unclosedQuotes);
  }

  private UnclosedQuotes mergedWith(final UnclosedQuotes next) {
    return new UnclosedQuotes(begin, next.end, lineEnd);
  }
}
