package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a541;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Collectors;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.analysis.tag.TagElement;

record TagRewriting(String text, CompleteTagElement tag) {

  private static final String STYLE_ATTRIBUTE = "style";
  private static final String DECLARATIONS_SEPARATOR = "; ";
  private static final String DECLARATION_END = ";";
  private static final char DOUBLE_QUOTE = '"';
  private static final char SINGLE_QUOTE = '\'';

  String content() {
    return text.substring(tag.startTag().end(), tag.endTag().begin());
  }

  String renamed(final String name) {
    return startTag(name, tag.startTag().attributes(), List.of()) + content() + endTag(name);
  }

  String styled(
      final String name, final List<String> declarations, final List<TagAttribute> keptAttributes) {
    return startTag(name, keptAttributes, declarations) + content() + endTag(name);
  }

  static String startTag(final String name, final String style) {
    return TagElement.TOKEN_START
        + name
        + (style.isEmpty() ? "" : " " + styleAttribute(style))
        + TagElement.TOKEN_END;
  }

  static String endTag(final String name) {
    return String.valueOf(TagElement.TOKEN_START)
        + TagElement.TOKEN_SLASH
        + name
        + TagElement.TOKEN_END;
  }

  private String startTag(
      final String name, final List<TagAttribute> attributes, final List<String> declarations) {
    final StringBuilder startTag = new StringBuilder().append(TagElement.TOKEN_START).append(name);
    final boolean mergeStyle = !declarations.isEmpty();
    for (final TagAttribute attribute : attributes) {
      if (!mergeStyle || !isStyle(attribute)) {
        startTag.append(' ').append(text, attribute.begin(), attribute.end());
      }
    }
    if (mergeStyle) {
      startTag.append(' ').append(styleAttribute(mergedStyle(declarations, attributes)));
    }
    return startTag.append(TagElement.TOKEN_END).toString();
  }

  private static String mergedStyle(
      final List<String> declarations, final List<TagAttribute> attributes) {
    final String added =
        declarations.stream()
            .map(declaration -> declaration + DECLARATION_END)
            .collect(Collectors.joining(" "));
    final String existing =
        attributes.stream()
            .filter(TagRewriting::isStyle)
            .map(TagAttribute::value)
            .filter(value -> value != null && !value.isBlank())
            .map(String::strip)
            .collect(Collectors.joining(DECLARATIONS_SEPARATOR));
    return existing.isEmpty() ? added : added + " " + existing.replace(DOUBLE_QUOTE, SINGLE_QUOTE);
  }

  private static String styleAttribute(final String style) {
    return STYLE_ATTRIBUTE + TagElement.TOKEN_ATTRIBUTE_VALUE + DOUBLE_QUOTE + style + DOUBLE_QUOTE;
  }

  static boolean isStyle(final TagAttribute attribute) {
    return STYLE_ATTRIBUTE.equalsIgnoreCase(attribute.name());
  }
}
