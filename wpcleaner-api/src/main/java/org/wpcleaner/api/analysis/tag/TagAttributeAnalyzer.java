package org.wpcleaner.api.analysis.tag;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.TextBrowser;

public final class TagAttributeAnalyzer {

  private static final String ATTRIBUTE_NAME_END = " \n\t\"'<>/=";
  private static final String UNQUOTED_ATTRIBUTE_VALUE_END = " \n\t\"'<>";
  private static final char ESCAPE = '\\';

  private final String text;

  public TagAttributeAnalyzer(final String text) {
    this.text = text;
  }

  public List<TagAttribute> extractAttributes(final TextBrowser.Cursor cursor) {
    return extractAttributes(cursor, text.length());
  }

  public List<TagAttribute> extractAttributes(final TextBrowser.Cursor cursor, final int end) {
    final List<TagAttribute> attributes = new ArrayList<>();
    Optional<TagAttribute> attribute = extractAttribute(cursor, end);
    while (attribute.isPresent()) {
      attributes.add(attribute.get());
      attribute = extractAttribute(cursor, end);
    }
    return attributes;
  }

  private Optional<TagAttribute> extractAttribute(final TextBrowser.Cursor cursor, final int end) {
    final int beginName = cursor.getIndex();
    cursor.moveAfterUntil(ATTRIBUTE_NAME_END, end);
    if (cursor.getIndex() == beginName) {
      return Optional.empty();
    }
    final int nameEnd = cursor.getIndex();
    final String name = text.substring(beginName, nameEnd);
    cursor.moveAfterWhitespace(end);
    if (cursor.getIndex() >= end
        || TagElement.TOKEN_ATTRIBUTE_VALUE != text.charAt(cursor.getIndex())) {
      return Optional.of(new TagAttribute(beginName, nameEnd, name, null, nameEnd));
    }
    cursor.moveNext();
    cursor.moveAfterWhitespace(end);
    final int valueBegin = valueBegin(cursor.getIndex(), end);
    final String value = extractAttributeValue(cursor, end);
    final int attributeEnd = cursor.getIndex();
    cursor.moveAfterWhitespace(end);
    return Optional.of(new TagAttribute(beginName, attributeEnd, name, value, valueBegin));
  }

  private int valueBegin(final int index, final int end) {
    if (isEscapedQuote(index, end)) {
      return index + 2;
    }
    return index < end && isQuote(text.charAt(index)) ? index + 1 : index;
  }

  private static boolean isQuote(final char character) {
    return character == '"' || character == '\'';
  }

  private boolean isEscapedQuote(final int index, final int end) {
    return index >= 0
        && index + 1 < end
        && text.charAt(index) == ESCAPE
        && isQuote(text.charAt(index + 1));
  }

  private String extractAttributeValue(final TextBrowser.Cursor cursor, final int end) {
    final int beginValue = cursor.getIndex();
    if (beginValue >= end) {
      return "";
    }
    if (isEscapedQuote(beginValue, end)) {
      return extractEscapedQuotedValue(cursor, text.charAt(beginValue + 1), end);
    }
    final char quote = text.charAt(beginValue);
    if (isQuote(quote)) {
      cursor.moveNext();
      final int beginQuotedValue = cursor.getIndex();
      cursor.moveAfterUntil("<>" + quote, end);
      final int endQuotedValue = cursor.getIndex();
      if (endQuotedValue < end && text.charAt(endQuotedValue) == quote) {
        cursor.moveNext();
      }
      return text.substring(beginQuotedValue, endQuotedValue);
    }
    while (cursor.getIndex() < end
        && UNQUOTED_ATTRIBUTE_VALUE_END.indexOf(text.charAt(cursor.getIndex())) < 0
        && !isSelfClosingEnd(cursor.getIndex(), end)) {
      cursor.moveNext();
    }
    return text.substring(beginValue, cursor.getIndex());
  }

  private String extractEscapedQuotedValue(
      final TextBrowser.Cursor cursor, final char quote, final int end) {
    cursor.moveNext();
    cursor.moveNext();
    final int beginQuotedValue = cursor.getIndex();
    final String valueEnd = "<>" + quote;
    cursor.moveAfterUntil(valueEnd, end);
    while (cursor.getIndex() < end
        && text.charAt(cursor.getIndex()) == quote
        && !isEscapedQuote(cursor.getIndex() - 1, end)) {
      cursor.moveNext();
      cursor.moveAfterUntil(valueEnd, end);
    }
    final int endQuotedValue = cursor.getIndex();
    if (endQuotedValue < end && text.charAt(endQuotedValue) == quote) {
      cursor.moveNext();
      return text.substring(beginQuotedValue, endQuotedValue - 1);
    }
    return text.substring(beginQuotedValue, endQuotedValue);
  }

  private boolean isSelfClosingEnd(final int index, final int end) {
    return text.charAt(index) == TagElement.TOKEN_SLASH
        && index + 1 < end
        && text.charAt(index + 1) == TagElement.TOKEN_END;
  }
}
