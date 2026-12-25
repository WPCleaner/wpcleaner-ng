package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a541;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.analysis.tag.TagElement;

record FontStyle(List<String> declarations, List<TagAttribute> keptAttributes, boolean safe) {

  private static final String COLOR_ATTRIBUTE = "color";
  private static final String FACE_ATTRIBUTE = "face";
  private static final String SIZE_ATTRIBUTE = "size";
  private static final Pattern HEXADECIMAL_COLOR_WITHOUT_HASH = Pattern.compile("[0-9a-fA-F]{6}");
  private static final Pattern CSS_COLOR = Pattern.compile("#(?:[0-9a-fA-F]{3}){1,2}|[a-zA-Z]+");
  private static final Pattern SIZE = Pattern.compile("([+-]?)(\\d{1,2})");
  private static final String UNSAFE_CHARACTERS = "{};\"<>";
  private static final List<String> SIZE_KEYWORDS =
      List.of("x-small", "small", "medium", "large", "x-large", "xx-large", "xxx-large");
  private static final int BASE_SIZE = 3;

  FontStyle {
    declarations = List.copyOf(declarations);
    keptAttributes = List.copyOf(keptAttributes);
  }

  static FontStyle of(final TagElement fontTag) {
    final List<String> declarations = new ArrayList<>();
    final List<TagAttribute> keptAttributes = new ArrayList<>();
    boolean safe = true;
    for (final TagAttribute attribute : fontTag.attributes()) {
      final String name = attribute.name().toLowerCase(Locale.ROOT);
      final String value = attribute.value() == null ? "" : attribute.value().strip();
      switch (name) {
        case COLOR_ATTRIBUTE, FACE_ATTRIBUTE, SIZE_ATTRIBUTE -> {
          if (value.isEmpty()) {
            safe = false;
          } else {
            final Declaration declaration = Declaration.of(name, value);
            declarations.add(declaration.css());
            safe &= declaration.safe();
          }
        }
        default -> {
          keptAttributes.add(attribute);
          safe &= TagRewriting.isStyle(attribute);
        }
      }
    }
    return new FontStyle(declarations, keptAttributes, safe);
  }

  private record Declaration(String css, boolean safe) {

    private static Declaration of(final String name, final String value) {
      return switch (name) {
        case COLOR_ATTRIBUTE -> color(value);
        case FACE_ATTRIBUTE -> new Declaration("font-family: " + value, isSafeValue(value));
        default -> size(value);
      };
    }

    private static Declaration color(final String value) {
      final String color =
          HEXADECIMAL_COLOR_WITHOUT_HASH.matcher(value).matches() ? "#" + value : value;
      return new Declaration("color: " + color, CSS_COLOR.matcher(color).matches());
    }

    private static Declaration size(final String value) {
      final Optional<String> keyword = sizeKeyword(value);
      return new Declaration("font-size: " + keyword.orElse(value), keyword.isPresent());
    }

    private static Optional<String> sizeKeyword(final String value) {
      final Matcher matcher = SIZE.matcher(value);
      if (!matcher.matches()) {
        return Optional.empty();
      }
      final int number = Integer.parseInt(matcher.group(2));
      final int size =
          switch (matcher.group(1)) {
            case "+" -> BASE_SIZE + number;
            case "-" -> BASE_SIZE - number;
            default -> number;
          };
      return Optional.of(SIZE_KEYWORDS.get(Math.clamp(size, 1, SIZE_KEYWORDS.size()) - 1));
    }

    private static boolean isSafeValue(final String value) {
      return value.chars().noneMatch(character -> UNSAFE_CHARACTERS.indexOf(character) >= 0);
    }
  }
}
