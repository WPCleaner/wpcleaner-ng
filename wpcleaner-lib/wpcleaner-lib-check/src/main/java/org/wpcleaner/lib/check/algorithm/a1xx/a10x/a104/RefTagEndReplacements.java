package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a104;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;

final class RefTagEndReplacements {

  private static final char SLASH = '/';
  private static final String EXTRA_END_CHARACTERS = "/\"'";
  private static final String SELF_CLOSING_END = " />";
  private static final String START_END = ">";

  private RefTagEndReplacements() {}

  static Optional<Replacement> compute(final String text, final TagElement tag) {
    if (tag.attributes().isEmpty()) {
      return Optional.empty();
    }
    final int attributesEnd = tag.attributes().getLast().end();
    final String extraCharacters =
        text.substring(attributesEnd, findClosingBegin(text, tag, attributesEnd)).strip();
    if (extraCharacters.isEmpty() || !isOnlyExtraEndCharacters(extraCharacters)) {
      return Optional.empty();
    }
    final boolean selfClosing = tag.kind() == TagKind.SELF_CLOSING;
    final boolean maybeSelfClosing = !selfClosing && extraCharacters.indexOf(SLASH) >= 0;
    return Optional.of(
        new Replacement(
            text.substring(tag.begin(), attributesEnd)
                + (selfClosing ? SELF_CLOSING_END : START_END),
            !maybeSelfClosing));
  }

  private static boolean isOnlyExtraEndCharacters(final String characters) {
    return characters
        .chars()
        .allMatch(
            character ->
                Character.isWhitespace(character) || EXTRA_END_CHARACTERS.indexOf(character) >= 0);
  }

  private static int findClosingBegin(
      final String text, final TagElement tag, final int attributesEnd) {
    final int beforeEnd = SkippedCharacters.WHITESPACE.backward(text, attributesEnd, tag.end() - 1);
    return tag.kind() == TagKind.SELF_CLOSING
            && beforeEnd > attributesEnd
            && text.charAt(beforeEnd - 1) == SLASH
        ? beforeEnd - 1
        : beforeEnd;
  }
}
