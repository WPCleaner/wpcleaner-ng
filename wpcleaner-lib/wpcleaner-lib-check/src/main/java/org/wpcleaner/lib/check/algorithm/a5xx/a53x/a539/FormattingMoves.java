package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.formatting.FormattingMarkup;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;

final class FormattingMoves {

  private static final char APOSTROPHE = '\'';
  private static final char NEW_LINE = '\n';

  private final Page page;
  private final FormattingElement formatting;
  private final Area area;
  private final FormattingMarkup inside;
  private final FormattingMarkup outside;

  FormattingMoves(final Page page, final FormattingElement formatting, final Crossing crossing) {
    this.page = page;
    this.formatting = formatting;
    this.area = crossing.area();
    this.inside = crossing.inside();
    this.outside = crossing.outside();
  }

  Optional<FormattingMove> suggest() {
    final boolean atBeginning =
        page.containsOnly(area.contentBegin(), inside.begin(), SkippedCharacters.SPACES);
    final boolean atEnd =
        page.containsOnly(inside.end(), area.contentEnd(), SkippedCharacters.SPACES);
    final boolean outsideAfter = outside.begin() >= area.end();
    final boolean outsideClose =
        outsideAfter
            ? page.containsOnly(area.end(), outside.begin(), SkippedCharacters.SPACES)
            : page.containsOnly(outside.end(), area.begin(), SkippedCharacters.SPACES);
    Optional<FormattingMove> move = Optional.empty();
    if (atBeginning) {
      move = suggestAtBeginning(outsideAfter, outsideClose);
    }
    if (atEnd) {
      move = move.or(() -> suggestAtEnd(outsideAfter, outsideClose));
    }
    return move;
  }

  private Optional<FormattingMove> suggestAtBeginning(
      final boolean outsideAfter, final boolean outsideClose) {
    if (outsideAfter && outsideClose) {
      return moveToBeginning(area.contentEnd(), outside);
    }
    if (!area.block() && (outsideAfter || !outsideClose)) {
      return moveToBeginning(area.begin(), inside);
    }
    return Optional.empty();
  }

  private Optional<FormattingMove> suggestAtEnd(
      final boolean outsideAfter, final boolean outsideClose) {
    if (!outsideClose && (outsideAfter || !area.block())) {
      return moveToEnd(inside, area.end());
    }
    if (!outsideAfter && outsideClose) {
      return moveToEnd(outside, area.contentBegin());
    }
    return Optional.empty();
  }

  private Optional<FormattingMove> moveToBeginning(final int begin, final FormattingMarkup markup) {
    final String text = page.text();
    return move(
        begin,
        markup.end(),
        text.substring(markup.begin(), markup.end()) + text.substring(begin, markup.begin()));
  }

  private Optional<FormattingMove> moveToEnd(final FormattingMarkup markup, final int end) {
    final String text = page.text();
    return move(
        markup.begin(),
        end,
        text.substring(markup.end(), end) + text.substring(markup.begin(), markup.end()));
  }

  private Optional<FormattingMove> move(final int begin, final int end, final String replacement) {
    return Optional.of(
        new FormattingMove(begin, end, new Replacement(replacement, isSafe(begin, end))));
  }

  private boolean isSafe(final int begin, final int end) {
    final String text = page.text();
    final long apostrophes =
        text.substring(begin, end).chars().filter(c -> c == APOSTROPHE).count();
    return apostrophes == inside.end() - inside.begin()
        && !isApostrophe(begin - 1)
        && !isApostrophe(end)
        && isOnlyFormattingOfItsLines();
  }

  private boolean isApostrophe(final int index) {
    return index >= 0 && index < page.text().length() && page.text().charAt(index) == APOSTROPHE;
  }

  private boolean isOnlyFormattingOfItsLines() {
    final String text = page.text();
    final int linesBegin = text.lastIndexOf(NEW_LINE, formatting.begin()) + 1;
    final int nextNewLine = text.indexOf(NEW_LINE, formatting.end());
    final int linesEnd = nextNewLine < 0 ? text.length() : nextNewLine;
    return page.analysis().getFormattings().stream()
            .filter(other -> other.begin() >= linesBegin && other.begin() < linesEnd)
            .count()
        == 1;
  }
}
