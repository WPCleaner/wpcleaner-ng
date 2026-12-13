package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112.AttributeAreas.AttributeArea;
import org.wpcleaner.lib.check.algorithm.a1xx.a11x.a112.AttributeScanner.Attribute;

final class StyleDeclarations {

  private static final Map<String, String> DEPRECATED_PROPERTIES =
      Map.ofEntries(
          Map.entry("-moz-border-radius", "border-radius"),
          Map.entry("-moz-border-radius-bottomleft", "border-bottom-left-radius"),
          Map.entry("-moz-border-radius-bottomright", "border-bottom-right-radius"),
          Map.entry("-moz-border-radius-topleft", "border-top-left-radius"),
          Map.entry("-moz-border-radius-topright", "border-top-right-radius"),
          Map.entry("-moz-box-shadow", "box-shadow"),
          Map.entry("-moz-column-count", "column-count"),
          Map.entry("-moz-column-gap", "column-gap"),
          Map.entry("-moz-column-width", "column-width"),
          Map.entry("-webkit-border-radius", "border-radius"),
          Map.entry("-webkit-column-count", "column-count"),
          Map.entry("-webkit-column-width", "column-width"));
  private static final String DEPRECATED_GRADIENT = "-moz-linear-gradient(";
  private static final char DECLARATION_END = ';';
  private static final char PROPERTY_END = ':';

  private StyleDeclarations() {}

  static Stream<CheckError> analyze(
      final String text, final AttributeArea area, final Attribute style) {
    final List<Declaration> declarations = parse(text, style);
    return IntStream.range(0, declarations.size())
        .boxed()
        .flatMap(index -> analyzeDeclaration(text, area, style, declarations, index).stream());
  }

  private static Optional<CheckError> analyzeDeclaration(
      final String text,
      final AttributeArea area,
      final Attribute style,
      final List<Declaration> declarations,
      final int index) {
    final Declaration declaration = declarations.get(index);
    final String standardProperty = DEPRECATED_PROPERTIES.get(declaration.property());
    if (standardProperty != null) {
      if (declarations.stream().anyMatch(other -> standardProperty.equals(other.property()))) {
        return Optional.of(remove(text, area, style, declarations, index, true));
      }
      return Optional.of(
          new CheckError(
              CheckAlgorithm112.ALGORITHM_NUMBER,
              declaration.begin(),
              declaration.end(),
              List.of(
                  new Replacement(
                      standardProperty
                          + text.substring(declaration.propertyEnd(), declaration.end()),
                      false))));
    }
    if (declaration.value(text).toLowerCase(Locale.ROOT).contains(DEPRECATED_GRADIENT)) {
      return Optional.of(remove(text, area, style, declarations, index, false));
    }
    return Optional.empty();
  }

  private static CheckError remove(
      final String text,
      final AttributeArea area,
      final Attribute style,
      final List<Declaration> declarations,
      final int index,
      final boolean automatic) {
    if (declarations.size() == 1) {
      return AttributeRemoval.remove(text, area, style, automatic);
    }
    if (index + 1 < declarations.size()) {
      return AttributeRemoval.removal(
          declarations.get(index).begin(), declarations.get(index + 1).begin(), automatic);
    }
    return AttributeRemoval.removal(
        declarations.get(index - 1).separatorEnd(),
        declarations.get(index).separatorEnd(),
        automatic);
  }

  private static List<Declaration> parse(final String text, final Attribute style) {
    final List<Declaration> declarations = new ArrayList<>();
    int begin = style.valueBegin();
    while (begin < style.valueEnd()) {
      final int separator = text.indexOf(DECLARATION_END, begin, style.valueEnd());
      final int end = separator < 0 ? style.valueEnd() : separator;
      final int separatorEnd = separator < 0 ? style.valueEnd() : separator + 1;
      parseDeclaration(text, begin, end, separatorEnd).ifPresent(declarations::add);
      begin = separatorEnd;
    }
    return declarations;
  }

  private static Optional<Declaration> parseDeclaration(
      final String text, final int begin, final int end, final int separatorEnd) {
    int declarationBegin = begin;
    while (declarationBegin < end && Character.isWhitespace(text.charAt(declarationBegin))) {
      declarationBegin++;
    }
    int declarationEnd = end;
    while (declarationEnd > declarationBegin
        && Character.isWhitespace(text.charAt(declarationEnd - 1))) {
      declarationEnd--;
    }
    final int propertyEnd = text.indexOf(PROPERTY_END, declarationBegin, declarationEnd);
    if (propertyEnd < 0) {
      return Optional.empty();
    }
    int nameEnd = propertyEnd;
    while (nameEnd > declarationBegin && Character.isWhitespace(text.charAt(nameEnd - 1))) {
      nameEnd--;
    }
    return Optional.of(
        new Declaration(
            declarationBegin,
            declarationEnd,
            separatorEnd,
            text.substring(declarationBegin, nameEnd).toLowerCase(Locale.ROOT),
            nameEnd));
  }

  private record Declaration(
      int begin, int end, int separatorEnd, String property, int propertyEnd) {

    String value(final String text) {
      return text.substring(propertyEnd, end);
    }
  }
}
