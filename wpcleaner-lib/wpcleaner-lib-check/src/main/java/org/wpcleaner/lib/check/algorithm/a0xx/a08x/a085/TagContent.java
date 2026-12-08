package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a085;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;

enum TagContent {
  BLANK,
  COMMENTED,
  NO_BREAK_SPACE,
  FILLED;

  private static final String HTML_SPACE = "&#x20;";
  private static final String HTML_NO_BREAK_SPACE = "&nbsp;";
  private static final char NO_BREAK_SPACE_CHARACTER = '\u00A0';
  private static final char COMMENT_START = '<';

  static TagContent find(final PageAnalysis analysis, final CompleteTagElement tag) {
    final String text = analysis.getText();
    final int contentEnd = tag.endTag().begin();
    TagContent content = BLANK;
    int index = tag.startTag().end();
    while (index < contentEnd) {
      final char character = text.charAt(index);
      if (Character.isWhitespace(character)) {
        index++;
      } else if (text.startsWith(HTML_SPACE, index)) {
        index += HTML_SPACE.length();
      } else if (noBreakSpaceLength(text, index) > 0) {
        content = NO_BREAK_SPACE;
        index += noBreakSpaceLength(text, index);
      } else if (character == COMMENT_START) {
        final Optional<CommentElement> comment = findCommentAt(analysis, index);
        if (comment.isEmpty()) {
          return FILLED;
        }
        content = content.withComment();
        index = comment.get().end();
      } else {
        return FILLED;
      }
    }
    return content;
  }

  private static int noBreakSpaceLength(final String text, final int index) {
    if (text.charAt(index) == NO_BREAK_SPACE_CHARACTER) {
      return 1;
    }
    return text.startsWith(HTML_NO_BREAK_SPACE, index) ? HTML_NO_BREAK_SPACE.length() : 0;
  }

  private static Optional<CommentElement> findCommentAt(
      final PageAnalysis analysis, final int index) {
    return analysis.getComments().stream().filter(comment -> comment.begin() == index).findFirst();
  }

  private TagContent withComment() {
    return this == BLANK ? COMMENTED : this;
  }
}
