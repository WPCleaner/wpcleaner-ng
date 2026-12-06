package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateElement;

public record IsbnElement(
    int begin,
    int end,
    String value,
    String number,
    boolean valid,
    boolean correct,
    boolean helpRequested,
    @Nullable TemplateElement template)
    implements Element {

  public static final String POSSIBLE_CHARACTERS = "0123456789X";
  public static final String EXTRA_CHARACTERS = "-  ";
  static final String INCORRECT_CHARACTERS = ":‐\u2011\t—=–#";

  private static final int ISBN_10_LENGTH = 10;
  private static final int ISBN_13_LENGTH = 13;

  public boolean isTemplateParameter() {
    return template != null;
  }

  public boolean hasValidChecksum() {
    return (number.length() == ISBN_10_LENGTH || number.length() == ISBN_13_LENGTH)
        && computeChecksum(number)
            .filter(checksum -> checksum == number.charAt(number.length() - 1))
            .isPresent();
  }

  public static String cleanNumber(final PageAnalysis analysis, final int begin, final int end) {
    final String text = analysis.getText();
    final StringBuilder number = new StringBuilder();
    int index = begin;
    while (index < end) {
      final Optional<Integer> skippedEnd = findSkippedEnd(analysis, index);
      if (skippedEnd.isPresent()) {
        index = skippedEnd.get();
      } else {
        final char character = Character.toUpperCase(text.charAt(index));
        if (POSSIBLE_CHARACTERS.indexOf(character) >= 0) {
          number.append(character);
        }
        index++;
      }
    }
    return number.toString();
  }

  private static Optional<Integer> findSkippedEnd(final PageAnalysis analysis, final int index) {
    if (analysis.getText().charAt(index) != TagElement.TOKEN_START) {
      return Optional.empty();
    }
    return analysis.getComments().stream()
        .filter(comment -> comment.begin() == index)
        .map(Element::end)
        .findFirst()
        .or(() -> findReferenceEnd(analysis, index));
  }

  private static Optional<Integer> findReferenceEnd(final PageAnalysis analysis, final int index) {
    return analysis.getCompleteTags().stream()
        .filter(tag -> tag.startTag().begin() == index && isReference(tag.startTag()))
        .map(tag -> tag.endTag().end())
        .findFirst()
        .or(
            () ->
                analysis.getTags().stream()
                    .filter(tag -> tag.begin() == index && tag.kind() == TagKind.SELF_CLOSING)
                    .filter(IsbnElement::isReference)
                    .map(Element::end)
                    .findFirst());
  }

  private static boolean isReference(final TagElement tag) {
    return tag.type().filter(WikiTagType.REF::equals).isPresent();
  }

  public static Optional<Character> computeChecksum(final String number) {
    if (number.length() == ISBN_10_LENGTH) {
      return computeIsbn10Checksum(number);
    }
    if (number.length() == ISBN_13_LENGTH) {
      return computeIsbn13Checksum(number);
    }
    return Optional.empty();
  }

  private static Optional<Character> computeIsbn10Checksum(final String number) {
    int sum = 0;
    for (int index = 0; index < ISBN_10_LENGTH - 1; index++) {
      final char digit = number.charAt(index);
      if (!Character.isDigit(digit)) {
        return Optional.empty();
      }
      sum += (ISBN_10_LENGTH - index) * (digit - '0');
    }
    final int checksum = (11 - sum % 11) % 11;
    return Optional.of(checksum < 10 ? (char) ('0' + checksum) : 'X');
  }

  private static Optional<Character> computeIsbn13Checksum(final String number) {
    int sum = 0;
    for (int index = 0; index < ISBN_13_LENGTH - 1; index++) {
      final char digit = number.charAt(index);
      if (!Character.isDigit(digit)) {
        return Optional.empty();
      }
      sum += (index % 2 == 0 ? 1 : 3) * (digit - '0');
    }
    return Optional.of((char) ('0' + (10 - sum % 10) % 10));
  }
}
