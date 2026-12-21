package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;

final class AreaReducer {

  private static final String APOSTROPHES = "''";
  private static final char APOSTROPHE = '\'';
  private static final int ITALIC_LENGTH = 2;
  private static final int BOLD_LENGTH = 3;
  private static final int BOLD_ITALIC_LENGTH = 5;

  private final PageAnalysis analysis;
  private final TagPairing pairing;
  private final String text;

  AreaReducer(final PageAnalysis analysis, final TagPairing pairing) {
    this.analysis = analysis;
    this.pairing = pairing;
    this.text = analysis.getText();
  }

  record Range(int begin, int end) {}

  Range reduce(final TagArea area) {
    Range current = new Range(area.begin(), area.end());
    Optional<Range> reduced = reduceOnce(current, area);
    while (reduced.isPresent()) {
      current = reduced.get();
      reduced = reduceOnce(current, area);
    }
    return current;
  }

  private Optional<Range> reduceOnce(final Range range, final TagArea area) {
    return trimWhitespace(range, area)
        .or(() -> removeComment(range, area))
        .or(() -> removeSurroundingTag(range, area))
        .or(() -> removeSurroundingFormatting(range, area));
  }

  private Optional<Range> trimWhitespace(final Range range, final TagArea area) {
    final int begin =
        Math.min(
            SkippedCharacters.SPACES_AND_NEW_LINES.forward(text, range.begin(), area.tag().begin()),
            area.tag().begin());
    final int end =
        Math.max(
            SkippedCharacters.SPACES_AND_NEW_LINES.backward(text, area.tag().end(), range.end()),
            area.tag().end());
    return begin == range.begin() && end == range.end()
        ? Optional.empty()
        : Optional.of(new Range(begin, end));
  }

  private Optional<Range> removeComment(final Range range, final TagArea area) {
    for (final CommentElement comment : analysis.getComments()) {
      if (comment.begin() == range.begin() && comment.end() <= area.tag().begin()) {
        return Optional.of(new Range(comment.end(), range.end()));
      }
      if (comment.end() == range.end() && comment.begin() >= area.tag().end()) {
        return Optional.of(new Range(range.begin(), comment.begin()));
      }
    }
    return Optional.empty();
  }

  private Optional<Range> removeSurroundingTag(final Range range, final TagArea area) {
    if (range.begin() >= area.tag().begin() || range.end() <= area.tag().end()) {
      return Optional.empty();
    }
    return pairing.findCompleteTag(range.begin(), range.end()).map(AreaReducer::contentOf);
  }

  private static Range contentOf(final CompleteTagElement tag) {
    final int contentBegin = tag.startTag().end();
    final int contentEnd = tag.endTag().begin();
    return new Range(contentBegin, contentEnd);
  }

  private Optional<Range> removeSurroundingFormatting(final Range range, final TagArea area) {
    if (range.begin() >= area.tag().begin()
        || range.end() <= area.tag().end()
        || text.charAt(range.begin()) != APOSTROPHE
        || text.charAt(range.end() - 1) != APOSTROPHE) {
      return Optional.empty();
    }
    final int length = countApostrophes(range.begin());
    if (!isFormattingLength(length)
        || !text.startsWith(String.valueOf(APOSTROPHE).repeat(length), range.end() - length)
        || containsFormattingInside(range.begin() + length, range.end() - length)) {
      return Optional.empty();
    }
    return Optional.of(new Range(range.begin() + length, range.end() - length));
  }

  private int countApostrophes(final int from) {
    int index = from;
    while (index < text.length() && text.charAt(index) == APOSTROPHE) {
      index++;
    }
    return index - from;
  }

  private static boolean isFormattingLength(final int length) {
    return length == ITALIC_LENGTH || length == BOLD_LENGTH || length == BOLD_ITALIC_LENGTH;
  }

  private boolean containsFormattingInside(final int begin, final int end) {
    return begin < end && text.substring(begin, end).contains(APOSTROPHES);
  }
}
