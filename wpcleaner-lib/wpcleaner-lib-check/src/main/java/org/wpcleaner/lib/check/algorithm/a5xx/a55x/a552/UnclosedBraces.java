package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a552;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

final class UnclosedBraces {

  private static final String OPENING = "{{";
  private static final String CLOSING = "}}";

  private final String text;
  private final TextExclusions exclusions;
  private int nextOpening;
  private int nextClosing;
  private int depth;

  UnclosedBraces(final PageAnalysis analysis) {
    this.text = analysis.getText();
    this.exclusions = TextExclusions.of(analysis);
    this.nextOpening = find(OPENING, 0);
    this.nextClosing = find(CLOSING, 0);
  }

  boolean areClosedAfterNext(final Transclusion transclusion) {
    if (!text.startsWith(CLOSING, transclusion.end())) {
      return false;
    }
    advanceTo(transclusion.begin());
    return depth > 0;
  }

  private void advanceTo(final int index) {
    int current = Math.min(nextOpening, nextClosing);
    while (current < index) {
      if (!exclusions.contains(current)) {
        depth = current == nextOpening ? depth + 1 : Math.max(0, depth - 1);
      }
      moveAfter(current);
      current = Math.min(nextOpening, nextClosing);
    }
  }

  private void moveAfter(final int braces) {
    if (braces == nextOpening) {
      nextOpening = find(OPENING, braces + OPENING.length());
    } else {
      nextClosing = find(CLOSING, braces + CLOSING.length());
    }
  }

  private int find(final String braces, final int from) {
    final int index = text.indexOf(braces, from);
    return index < 0 ? text.length() : index;
  }
}
