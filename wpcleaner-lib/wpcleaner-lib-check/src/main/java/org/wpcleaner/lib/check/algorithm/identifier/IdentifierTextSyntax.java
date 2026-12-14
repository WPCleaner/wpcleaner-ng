package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

public record IdentifierTextSyntax(
    String prefix,
    String incorrectPrefix,
    IncorrectPrefixEnd incorrectPrefixEnd,
    String incorrectBeginCharacters,
    IdentifierTextNumber.Scanner numberScanner) {

  public enum IncorrectPrefixEnd {
    ANY_CHARACTER,
    NOT_DIGIT
  }

  private static final String ANCHOR_SEPARATOR = "#";

  String prefixFirstCharacters() {
    return prefix.substring(0, 1) + incorrectPrefix.charAt(0);
  }

  boolean isPrefixFirstCharacter(final char character) {
    return character == prefix.charAt(0) || character == incorrectPrefix.charAt(0);
  }

  boolean acceptsIncorrectPrefixEnd(final String text, final int prefixEnd) {
    return incorrectPrefixEnd == IncorrectPrefixEnd.ANY_CHARACTER
        || prefixEnd == text.length()
        || !Character.isDigit(text.charAt(prefixEnd));
  }

  String anchorLink() {
    return IdentifierTextSeparator.INTERNAL_LINK_BEGIN + prefix + ANCHOR_SEPARATOR;
  }
}
