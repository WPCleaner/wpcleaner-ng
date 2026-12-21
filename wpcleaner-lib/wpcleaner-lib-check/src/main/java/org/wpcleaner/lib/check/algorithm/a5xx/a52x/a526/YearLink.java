package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a526;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;

record YearLink(
    InternalLinkElement link,
    String fullTarget,
    String displayedYear,
    String textAfterYear,
    long linkedYear) {

  private static final String TEXT_AFTER_YEAR_CHARACTERS = " .,:;";
  private static final char ANCHOR = '#';

  static Optional<YearLink> of(final InternalLinkElement link, final YearLinkSettings settings) {
    if (link.text() == null) {
      return Optional.empty();
    }
    final String text = link.text();
    final String fullTarget =
        link.anchor() == null ? link.target() : link.target() + ANCHOR + link.anchor();
    final int displayedLength = countDigits(text);
    final int linkedLength = countDigits(fullTarget);
    if (!isDisplayedYear(text, displayedLength, settings)
        || !isLinkedYear(fullTarget, linkedLength, settings)) {
      return Optional.empty();
    }
    final long displayed = Long.parseLong(text.substring(0, displayedLength));
    final long linked = Long.parseLong(fullTarget.substring(0, linkedLength));
    if (displayed <= 0 || linked <= 0 || isCloseTo(displayed, linked, settings)) {
      return Optional.empty();
    }
    return Optional.of(
        new YearLink(
            link,
            fullTarget,
            text.substring(0, displayedLength),
            text.substring(displayedLength),
            linked));
  }

  private static boolean isDisplayedYear(
      final String text, final int length, final YearLinkSettings settings) {
    return isYearLength(length, settings) && hasOnlyTextAfterYear(text, length);
  }

  private static boolean isLinkedYear(
      final String target, final int length, final YearLinkSettings settings) {
    return isYearLength(length, settings) && hasOnlySpacedWordsAfterYear(target, length);
  }

  boolean isDisplayedAloneInText() {
    return textAfterYear.isEmpty();
  }

  private static boolean isCloseTo(
      final long displayed, final long linked, final YearLinkSettings settings) {
    return displayed < linked + settings.minAbove() && displayed > linked - settings.minBelow();
  }

  private static boolean isYearLength(final int length, final YearLinkSettings settings) {
    return settings.minLength() <= length && length <= settings.maxLength();
  }

  private static boolean hasOnlyTextAfterYear(final String text, final int yearLength) {
    return text.substring(yearLength).chars().allMatch(YearLink::isTextAfterYear);
  }

  private static boolean isTextAfterYear(final int character) {
    return TEXT_AFTER_YEAR_CHARACTERS.indexOf(character) >= 0;
  }

  private static boolean hasOnlySpacedWordsAfterYear(final String target, final int yearLength) {
    return yearLength == target.length()
        || (Character.isWhitespace(target.charAt(yearLength))
            && target.substring(yearLength).chars().noneMatch(Character::isDigit));
  }

  private static int countDigits(final String text) {
    int count = 0;
    while (count < text.length() && Character.isDigit(text.charAt(count))) {
      count++;
    }
    return count;
  }
}
