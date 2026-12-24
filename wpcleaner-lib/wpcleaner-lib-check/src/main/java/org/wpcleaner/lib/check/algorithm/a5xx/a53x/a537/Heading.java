package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a537;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.formatting.FormattingType;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

record Heading(
    String text, int contentBegin, int contentEnd, List<FormattingElement> unclosedFormattings) {

  private static final String APOSTROPHE = "'";
  private static final String QUOTATION_MARK = "\"";
  private static final String ITALIC_MARKUP = "''";
  private static final String BOLD_MARKUP = "'''";

  boolean hasUnclosedFormattings() {
    return !unclosedFormattings.isEmpty();
  }

  CheckError toError() {
    return new CheckError(
        CheckAlgorithm537.ALGORITHM_NUMBER, errorBegin(), contentEnd, replacements());
  }

  private int errorBegin() {
    return unclosedFormattings.getFirst().begin();
  }

  private List<Replacement> replacements() {
    if (!areAllClosedByTheEndOfTheHeading() || isBlankWithoutMarkups()) {
      return List.of();
    }
    final List<Replacement> replacements = new ArrayList<>();
    if (canBeClosedAtTheEnd()) {
      replacements.add(new Replacement(closedAtTheEnd(), false));
    }
    replacements.add(new Replacement(withoutMarkups(errorBegin()), isSafeRemoval()));
    return replacements;
  }

  private boolean areAllClosedByTheEndOfTheHeading() {
    return unclosedFormattings.stream().allMatch(formatting -> formatting.end() >= contentEnd);
  }

  private boolean isBlankWithoutMarkups() {
    return withoutMarkups(contentBegin).isBlank();
  }

  private boolean canBeClosedAtTheEnd() {
    return !text.substring(0, contentEnd).endsWith(APOSTROPHE);
  }

  private String closedAtTheEnd() {
    final StringBuilder closed = new StringBuilder(text.substring(errorBegin(), contentEnd));
    unclosedFormattings.stream()
        .map(formatting -> formatting.type() == FormattingType.ITALIC ? ITALIC_MARKUP : BOLD_MARKUP)
        .forEach(closed::append);
    return closed.toString();
  }

  private String withoutMarkups(final int begin) {
    final StringBuilder remaining = new StringBuilder();
    int index = begin;
    for (final FormattingElement formatting : unclosedFormattings) {
      remaining.append(text, index, formatting.opening().begin());
      index = formatting.opening().end();
    }
    return remaining.append(text, index, contentEnd).toString();
  }

  private boolean isSafeRemoval() {
    final String precedingContent = text.substring(contentBegin, errorBegin());
    return unclosedFormattings.getLast().opening().end() == contentEnd
        && !precedingContent.contains(APOSTROPHE)
        && !precedingContent.contains(QUOTATION_MARK);
  }
}
