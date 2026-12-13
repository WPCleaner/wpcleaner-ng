package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a104;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.wpcleaner.api.analysis.tag.TagBuilder;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.Replacement;

final class RefNameReplacements {

  static final String REF_WITHOUT_NAME =
      TagBuilder.from(WikiTagType.REF.getNormalizedName()).build();
  private static final Set<String> EMPTY_NAMES = Set.of("<ref name>", "<ref name=>", "<ref name >");
  private static final String EQUAL_SIGNS = "=";
  private static final String SPACES = " ";
  private static final String SLASHES = "/";
  private static final String NAME_OPENING = " \"'”“";
  private static final String NAME_PUNCTUATION = " -_,.";
  private static final String NAME_CLOSING = " \"'”»“";
  private static final String AFTER_SLASH = " \"";
  private static final String VALUE_CLOSING = "  /\"″“”„’»";
  private static final String VALUE_OPENING = "=  \"″“”„‘’»";
  private static final String VALUE_BEGIN_SEPARATORS = "=\"\n";
  private static final char QUOTE = '"';
  private static final char CURLY_QUOTE = '”';
  private static final String CURLY_QUOTES = "”“";
  private static final String SELF_CLOSING_END = " />";
  private static final String START_END = ">";

  private RefNameReplacements() {}

  static List<Replacement> compute(final String text, final RefNameTag tag) {
    if (!tag.isClosed(text)) {
      return List.of();
    }
    final int equalSign = findEqualSign(text, tag);
    return fromSimpleName(text, tag, equalSign).or(() -> fromValue(text, tag, equalSign)).stream()
        .toList();
  }

  private static int findEqualSign(final String text, final RefNameTag tag) {
    final int index = skip(text, tag.nameEnd(), tag.end(), SPACES);
    return text.charAt(index) == '=' ? index : -1;
  }

  private static Optional<Replacement> fromSimpleName(
      final String text, final RefNameTag tag, final int equalSign) {
    final int limit = tag.end() - 1;
    final int afterEqualSigns =
        skip(text, equalSign >= 0 ? equalSign : tag.nameEnd(), limit, EQUAL_SIGNS);
    final int nameBegin = skip(text, afterEqualSigns, limit, NAME_OPENING);
    int index = nameBegin;
    while (index < limit && isNameCharacter(text.charAt(index))) {
      index++;
    }
    final int nameEnd = skipBackward(text, index, nameBegin, SPACES);
    final int slashBegin = skip(text, index, limit, NAME_CLOSING);
    final int slashEnd = skip(text, slashBegin, limit, SLASHES);
    if (skip(text, slashEnd, limit, AFTER_SLASH) != limit) {
      return Optional.empty();
    }
    final boolean selfClosing = slashEnd > slashBegin;
    if (nameEnd > nameBegin) {
      return Optional.of(
          new Replacement(
              buildTag(text, tag, text.substring(nameBegin, nameEnd), selfClosing),
              isSimpleNameAutomatic(text, equalSign, nameBegin, nameEnd)));
    }
    if (selfClosing) {
      return Optional.empty();
    }
    return Optional.of(new Replacement(REF_WITHOUT_NAME, EMPTY_NAMES.contains(tag.original(text))));
  }

  private static boolean isSimpleNameAutomatic(
      final String text, final int equalSign, final int nameBegin, final int nameEnd) {
    if (equalSign < 0) {
      return false;
    }
    final char afterEqualSign = text.charAt(equalSign + 1);
    if (afterEqualSign == QUOTE) {
      return text.substring(nameBegin, nameEnd).chars().allMatch(Character::isLetterOrDigit);
    }
    if (afterEqualSign == CURLY_QUOTE) {
      return CURLY_QUOTES.indexOf(text.charAt(nameEnd)) >= 0;
    }
    return nameBegin == equalSign + 1 && text.charAt(nameEnd) == QUOTE;
  }

  private static Optional<Replacement> fromValue(
      final String text, final RefNameTag tag, final int equalSign) {
    if (equalSign < 0) {
      return Optional.empty();
    }
    final int beforeEnd = skipBackward(text, tag.end() - 1, equalSign, SPACES);
    final boolean selfClosing = text.charAt(beforeEnd - 1) == '/';
    final int valueEnd = skipBackward(text, beforeEnd, equalSign, VALUE_CLOSING);
    int index = valueEnd;
    while (index > equalSign && VALUE_BEGIN_SEPARATORS.indexOf(text.charAt(index - 1)) < 0) {
      index--;
    }
    final int separator = index - 1;
    if (separator != equalSign && separator != equalSign + 1) {
      return Optional.empty();
    }
    final int valueBegin = skip(text, equalSign, valueEnd, VALUE_OPENING);
    if (valueBegin >= valueEnd) {
      return Optional.empty();
    }
    return Optional.of(
        new Replacement(
            buildTag(text, tag, text.substring(valueBegin, valueEnd), selfClosing), false));
  }

  private static String buildTag(
      final String text, final RefNameTag tag, final String name, final boolean selfClosing) {
    return tag.beforeValue(text)
        + EQUAL_SIGNS
        + QUOTE
        + name
        + QUOTE
        + (selfClosing ? SELF_CLOSING_END : START_END);
  }

  private static boolean isNameCharacter(final char character) {
    return Character.isLetterOrDigit(character) || NAME_PUNCTUATION.indexOf(character) >= 0;
  }

  private static int skip(
      final String text, final int begin, final int limit, final String characters) {
    int index = begin;
    while (index < limit && characters.indexOf(text.charAt(index)) >= 0) {
      index++;
    }
    return index;
  }

  private static int skipBackward(
      final String text, final int end, final int limit, final String characters) {
    int index = end;
    while (index > limit && characters.indexOf(text.charAt(index - 1)) >= 0) {
      index--;
    }
    return index;
  }
}
