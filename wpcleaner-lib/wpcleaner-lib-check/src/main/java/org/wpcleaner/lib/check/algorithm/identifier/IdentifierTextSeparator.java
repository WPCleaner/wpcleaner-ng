package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.lib.check.algorithm.Innermost;

public record IdentifierTextSeparator(
    int end,
    boolean correct,
    @Nullable InternalLinkElement internalLink,
    @Nullable ExternalLinkElement externalLink) {

  public static final String INTERNAL_LINK_BEGIN = "[[";
  public static final String INTERNAL_LINK_END = "]]";

  private static final char SPACE = ' ';
  private static final char LINK_BEGIN = '[';

  public static IdentifierTextSeparator scan(
      final PageAnalysis analysis, final int begin, final String incorrectCharacters) {
    final String text = analysis.getText();
    int index = begin;
    boolean spaceFound = false;
    boolean correct = true;
    while (index < text.length()) {
      final char character = text.charAt(index);
      if (character == SPACE) {
        spaceFound = true;
      } else if (incorrectCharacters.indexOf(character) >= 0) {
        correct = false;
      } else if (character == LINK_BEGIN) {
        return scanLink(analysis, index);
      } else {
        break;
      }
      index++;
    }
    return new IdentifierTextSeparator(index, correct && spaceFound, null, null);
  }

  private static IdentifierTextSeparator scanLink(final PageAnalysis analysis, final int index) {
    final Optional<InternalLinkElement> internalLink =
        Innermost.findBeginningAt(analysis.getInternalLinks(), index);
    if (internalLink.isPresent()) {
      final int textBegin =
          internalLink.get().textBegin().orElse(index + INTERNAL_LINK_BEGIN.length());
      return new IdentifierTextSeparator(textBegin, false, internalLink.get(), null);
    }
    return Innermost.findBeginningAt(analysis.getExternalLinks(), index)
        .map(
            externalLink -> {
              final int textBegin = externalLink.textBegin().orElse(index + 1);
              return new IdentifierTextSeparator(textBegin, false, null, externalLink);
            })
        .orElseGet(() -> new IdentifierTextSeparator(index, false, null, null));
  }

  public int extendEnd(final String text, final int begin, final int numberEnd) {
    if (internalLink != null && numberEnd + INTERNAL_LINK_END.length() == internalLink.end()) {
      return internalLink.end();
    }
    if (externalLink != null && numberEnd + 1 == externalLink.end()) {
      return externalLink.end();
    }
    if (text.startsWith(INTERNAL_LINK_BEGIN, begin)
        && text.startsWith(INTERNAL_LINK_END, numberEnd)) {
      return numberEnd + INTERNAL_LINK_END.length();
    }
    return numberEnd;
  }
}
