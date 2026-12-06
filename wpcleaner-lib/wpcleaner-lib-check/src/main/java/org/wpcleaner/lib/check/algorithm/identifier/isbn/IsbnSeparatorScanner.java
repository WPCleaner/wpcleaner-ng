package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.lib.check.algorithm.Innermost;

final class IsbnSeparatorScanner {

  private static final char SPACE = ' ';
  private static final char LINK_BEGIN = '[';
  private static final String INCORRECT_BEGIN_CHARACTERS = ":;‐\u2011\t—=–#('|.\u202F";
  private static final List<String> INCORRECT_BEGIN_STRINGS = List.of("&nbsp;");

  private final PageAnalysis analysis;
  private final String text;
  private int index;
  private boolean spaceFound;
  private boolean correct = true;
  private @Nullable InternalLinkElement internalLink;
  private @Nullable ExternalLinkElement externalLink;

  IsbnSeparatorScanner(final PageAnalysis analysis, final int begin) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.index = begin;
  }

  IsbnSeparator scan() {
    boolean separatorContinues = true;
    while (separatorContinues && index < text.length()) {
      separatorContinues = scanCharacter(text.charAt(index));
    }
    return new IsbnSeparator(index, correct && spaceFound, internalLink, externalLink);
  }

  private boolean scanCharacter(final char character) {
    if (character == SPACE) {
      spaceFound = true;
      index++;
      return true;
    }
    if (character == LINK_BEGIN) {
      scanLink();
      return false;
    }
    if (character == TagElement.TOKEN_START) {
      scanTag();
      return false;
    }
    if (INCORRECT_BEGIN_CHARACTERS.indexOf(character) >= 0) {
      skipIncorrect(1);
      return true;
    }
    return scanIncorrectString();
  }

  private void scanLink() {
    final Optional<InternalLinkElement> internal =
        Innermost.findBeginningAt(analysis.getInternalLinks(), index);
    if (internal.isPresent()) {
      internalLink = internal.get();
      correct = false;
      final String linkText = internal.get().text();
      index =
          linkText == null
              ? index + IsbnSeparator.INTERNAL_LINK_BEGIN.length()
              : internal.get().end() - IsbnSeparator.INTERNAL_LINK_END.length() - linkText.length();
      return;
    }
    Innermost.findBeginningAt(analysis.getExternalLinks(), index).ifPresent(this::scanExternalLink);
  }

  private void scanExternalLink(final ExternalLinkElement link) {
    externalLink = link;
    correct = false;
    final String linkText = link.text();
    index = linkText == null ? index + 1 : link.end() - 1 - linkText.length();
  }

  private void scanTag() {
    Innermost.findBeginningAt(analysis.getTags(), index)
        .ifPresent(
            tag -> {
              correct = false;
              index = tag.end();
            });
  }

  private boolean scanIncorrectString() {
    final Optional<String> incorrectString =
        INCORRECT_BEGIN_STRINGS.stream()
            .filter(string -> text.startsWith(string, index))
            .findFirst();
    incorrectString.ifPresent(string -> skipIncorrect(string.length()));
    return incorrectString.isPresent();
  }

  private void skipIncorrect(final int length) {
    correct = false;
    index += length;
  }
}
