package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ExtraTextFinder {

  private static final String PUNCTUATION_BEFORE = ",-–—:(";
  private static final String PUNCTUATION_BEFORE_EXCLUDED = "\".;";
  private static final String PUNCTUATION_AFTER = ",-–—:).;";
  private static final char QUOTATION_MARK = '"';
  private static final char APOSTROPHE = '\'';
  private static final Set<Integer> FORMATTING_APOSTROPHES = Set.of(2, 3, 5);

  private final String text;
  private final PageConfiguration configuration;

  ExtraTextFinder(final String text, final PageConfiguration configuration) {
    this.text = text;
    this.configuration = configuration;
  }

  ExtraText find(final LinkPositions positions, final InnerElement inner) {
    final ExtraText formatted = widenAroundFormatting(positions, inner);
    final ExtraText before = extendBefore(positions, formatted);
    final ExtraText after = extendAfter(positions, before);
    return new ExtraText(
        after.begin(),
        after.end(),
        after.shortEnd(),
        after.automatic() && after.end() == positions.closeBracket());
  }

  private ExtraText widenAroundFormatting(final LinkPositions positions, final InnerElement inner) {
    int begin = inner.begin();
    int end = inner.end();
    int shortEnd = end;
    boolean widened = true;
    while (widened) {
      widened = false;
      final int apostrophes = countApostrophes(end, positions.closeBracket());
      if (isSurroundedByFormatting(positions, begin, end, apostrophes)) {
        begin -= apostrophes;
        end += apostrophes;
        shortEnd = end;
        widened = true;
      }
      if (isSurroundedByQuotationMarks(positions, begin, end)) {
        begin--;
        end++;
        widened = true;
      }
    }
    while (begin > positions.urlEnd() && LinkPositions.isSpace(text.charAt(begin - 1))) {
      begin--;
    }
    return new ExtraText(begin, end, shortEnd, false);
  }

  private boolean isSurroundedByFormatting(
      final LinkPositions positions, final int begin, final int end, final int apostrophes) {
    return FORMATTING_APOSTROPHES.contains(apostrophes)
        && begin - apostrophes >= positions.textBegin()
        && text.startsWith(text.substring(end, end + apostrophes), begin - apostrophes);
  }

  private boolean isSurroundedByQuotationMarks(
      final LinkPositions positions, final int begin, final int end) {
    return begin > positions.textBegin()
        && end < positions.closeBracket()
        && text.charAt(begin - 1) == QUOTATION_MARK
        && text.charAt(end) == QUOTATION_MARK;
  }

  private int countApostrophes(final int begin, final int limit) {
    int end = begin;
    while (end < limit && text.charAt(end) == APOSTROPHE) {
      end++;
    }
    return end - begin;
  }

  private ExtraText extendBefore(final LinkPositions positions, final ExtraText extra) {
    int begin = extra.begin();
    boolean automatic = false;
    boolean extended = true;
    while (extended && positions.urlEnd() < begin) {
      extended = false;
      final Optional<TextBefore> textBefore = findTextBefore(positions, begin);
      if (textBefore.isPresent()) {
        begin -= textBefore.get().text().length();
        automatic |= textBefore.get().automatic();
        extended = true;
      } else {
        while (begin > positions.urlEnd() && isSeparatorBefore(text.charAt(begin - 1))) {
          automatic |= isPunctuationBefore(text.charAt(begin - 1));
          begin--;
          extended = true;
        }
        automatic |= !extended && isExcludedPunctuationBefore(begin, extra.end());
      }
    }
    return new ExtraText(begin, extra.end(), extra.shortEnd(), automatic);
  }

  private Optional<TextBefore> findTextBefore(final LinkPositions positions, final int begin) {
    final int prefixBegin = positions.urlEnd() + 1;
    return configuration.textsBefore().stream()
        .filter(textBefore -> begin - textBefore.text().length() >= prefixBegin)
        .filter(
            textBefore ->
                text.regionMatches(
                    true,
                    begin - textBefore.text().length(),
                    textBefore.text(),
                    0,
                    textBefore.text().length()))
        .filter(
            textBefore -> isSeparatorBefore(text.charAt(begin - textBefore.text().length() - 1)))
        .findFirst();
  }

  private boolean isExcludedPunctuationBefore(final int begin, final int end) {
    final char previous = text.charAt(begin - 1);
    return PUNCTUATION_BEFORE_EXCLUDED.indexOf(previous) >= 0 && previous != text.charAt(end);
  }

  private ExtraText extendAfter(final LinkPositions positions, final ExtraText extra) {
    int end = extra.end();
    int shortEnd = extra.shortEnd();
    boolean extended = true;
    while (extended) {
      final int textAfterEnd = skipTextsAfter(end, positions.closeBracket());
      final int separatorsEnd =
          textAfterEnd > end ? textAfterEnd : skipSeparatorsAfter(end, positions.closeBracket());
      if (textAfterEnd == end && shortEnd == end) {
        shortEnd = separatorsEnd;
      }
      extended = separatorsEnd > end;
      end = separatorsEnd;
    }
    return new ExtraText(extra.begin(), end, shortEnd, extra.automatic());
  }

  private int skipTextsAfter(final int begin, final int limit) {
    int end = begin;
    for (final Pattern pattern : configuration.textsAfter()) {
      final Matcher matcher = pattern.matcher(text).region(end, limit);
      if (matcher.lookingAt() && matcher.end() > end) {
        end = matcher.end();
      }
    }
    return end;
  }

  private int skipSeparatorsAfter(final int begin, final int limit) {
    int end = begin;
    while (end < limit && isSeparatorAfter(text.charAt(end))) {
      end++;
    }
    return end;
  }

  private static boolean isSeparatorBefore(final char character) {
    return LinkPositions.isSpace(character) || isPunctuationBefore(character);
  }

  private static boolean isPunctuationBefore(final char character) {
    return PUNCTUATION_BEFORE.indexOf(character) >= 0;
  }

  private static boolean isSeparatorAfter(final char character) {
    return LinkPositions.isSpace(character) || PUNCTUATION_AFTER.indexOf(character) >= 0;
  }
}
