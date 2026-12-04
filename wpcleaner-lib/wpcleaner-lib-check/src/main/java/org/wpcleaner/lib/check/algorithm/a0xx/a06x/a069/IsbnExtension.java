package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;

record IsbnExtension(int begin, int end, Delimiters before, Delimiters after, String textAfter) {

  private static final char PARENTHESIS_OPEN = '(';
  private static final char PARENTHESIS_CLOSE = ')';
  private static final char SQUARE_BRACKET_OPEN = '[';
  private static final char SQUARE_BRACKET_CLOSE = ']';
  private static final char DOT = '.';

  static IsbnExtension of(
      final PageAnalysis analysis, final int initialBegin, final int initialEnd) {
    final Bound before = extendBackward(analysis, initialBegin);
    final Bound after = extendForward(analysis, initialEnd);
    return new IsbnExtension(
        before.index(), after.index(), before.delimiters(), after.delimiters(), after.text());
  }

  private static Bound extendBackward(final PageAnalysis analysis, final int initialBegin) {
    final String text = analysis.getText();
    int parenthesis = 0;
    int squareBracket = 0;
    int small = 0;
    int begin = initialBegin;
    while (begin > 0) {
      final char previous = text.charAt(begin - 1);
      final Optional<TagElement> smallTag = findSmallTag(analysis, begin, TagKind.START);
      if (previous == PARENTHESIS_OPEN) {
        parenthesis++;
        begin--;
      } else if (previous == SQUARE_BRACKET_OPEN) {
        squareBracket++;
        begin--;
      } else if (smallTag.isPresent()) {
        small++;
        begin = smallTag.get().begin();
      } else {
        break;
      }
    }
    return new Bound(begin, new Delimiters(parenthesis, squareBracket, small), "");
  }

  private static Bound extendForward(final PageAnalysis analysis, final int initialEnd) {
    final String text = analysis.getText();
    int parenthesis = 0;
    int squareBracket = 0;
    int small = 0;
    int end = initialEnd;
    final StringBuilder textAfter = new StringBuilder();
    while (end < text.length()) {
      final char next = text.charAt(end);
      final Optional<TagElement> smallTag = findSmallTag(analysis, end, TagKind.END);
      if (next == PARENTHESIS_CLOSE) {
        parenthesis++;
        end++;
      } else if (next == SQUARE_BRACKET_CLOSE) {
        squareBracket++;
        end++;
      } else if (next == DOT) {
        textAfter.append(DOT);
        end++;
      } else if (smallTag.isPresent()) {
        small++;
        end = smallTag.get().end();
      } else {
        break;
      }
    }
    return new Bound(end, new Delimiters(parenthesis, squareBracket, small), textAfter.toString());
  }

  private static Optional<TagElement> findSmallTag(
      final PageAnalysis analysis, final int index, final TagKind kind) {
    return analysis.getTags().stream()
        .filter(tag -> tag.kind() == kind)
        .filter(tag -> kind == TagKind.START ? tag.end() == index : tag.begin() == index)
        .filter(tag -> tag.type().filter(HtmlTagType.SMALL::equals).isPresent())
        .findFirst();
  }

  boolean surrounds(final int initialBegin, final int initialEnd) {
    return begin < initialBegin && end > initialEnd;
  }

  boolean isSymmetric() {
    return before.equals(after);
  }

  boolean matches(final UseTemplate useTemplate) {
    return (before.parenthesis() > 0) == useTemplate.parenthesis()
        && (before.small() > 0) == useTemplate.small();
  }

  record Delimiters(int parenthesis, int squareBracket, int small) {}

  private record Bound(int index, Delimiters delimiters, String text) {}
}
