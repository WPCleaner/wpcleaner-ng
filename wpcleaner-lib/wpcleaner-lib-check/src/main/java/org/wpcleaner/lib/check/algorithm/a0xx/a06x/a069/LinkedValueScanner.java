package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.algorithm.Innermost;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnElement;

final class LinkedValueScanner {

  private static final String SPACES = "  ";
  private static final List<String> FIRST_SEPARATORS = List.of("&nbsp;", "&#x20;");
  private static final List<String> TAGS_IN_NOWIKI = List.of("<bdi>");
  private static final List<String> NUMBER_LABELS = List.of("10", "13");
  private static final char LABEL_END = ':';

  private final PageAnalysis analysis;
  private final String text;

  LinkedValueScanner(final PageAnalysis analysis) {
    this.analysis = analysis;
    this.text = analysis.getText();
  }

  int findValueBegin(final int linkEnd) {
    return skipNumberLabel(skipSeparators(linkEnd));
  }

  private int skipSeparators(final int begin) {
    int index = begin;
    boolean skipped = true;
    while (skipped && index < text.length()) {
      skipped = false;
      if (SPACES.indexOf(text.charAt(index)) >= 0) {
        index++;
        skipped = true;
      } else {
        for (final String separator : FIRST_SEPARATORS) {
          if (text.startsWith(separator, index)) {
            index += separator.length();
            skipped = true;
          }
        }
      }
    }
    return index;
  }

  private int skipNumberLabel(final int begin) {
    return NUMBER_LABELS.stream()
        .filter(label -> text.startsWith(label, begin))
        .map(label -> skipSpaces(begin + label.length()))
        .filter(labelEnd -> labelEnd < text.length() && text.charAt(labelEnd) == LABEL_END)
        .map(labelEnd -> skipSeparators(labelEnd + 1))
        .findFirst()
        .orElse(begin);
  }

  private int skipSpaces(final int begin) {
    int index = begin;
    while (index < text.length() && SPACES.indexOf(text.charAt(index)) >= 0) {
      index++;
    }
    return index;
  }

  int skipTags(final int begin) {
    int index = begin;
    Optional<Integer> tagEnd = findTagEnd(index);
    while (tagEnd.isPresent()) {
      index = tagEnd.get();
      tagEnd = findTagEnd(index);
    }
    return index;
  }

  private Optional<Integer> findTagEnd(final int index) {
    return Innermost.findBeginningAt(analysis.getTags(), index)
        .map(Element::end)
        .or(() -> findTagInNowikiEnd(index));
  }

  private Optional<Integer> findTagInNowikiEnd(final int index) {
    return TAGS_IN_NOWIKI.stream()
        .filter(tag -> text.startsWith(tag, index) && isInNowiki(index))
        .map(tag -> index + tag.length())
        .findFirst();
  }

  private boolean isInNowiki(final int index) {
    return analysis.getCompleteTags().stream()
        .filter(tag -> tag.startTag().type().filter(WikiTagType.NOWIKI::equals).isPresent())
        .anyMatch(tag -> tag.startTag().end() <= index && index < tag.endTag().begin());
  }

  int skipIsbnCharacters(final int begin) {
    int index = begin;
    while (index < text.length()
        && (IsbnElement.POSSIBLE_CHARACTERS.indexOf(text.charAt(index)) >= 0
            || IsbnElement.EXTRA_CHARACTERS.indexOf(text.charAt(index)) >= 0)) {
      index++;
    }
    while (index > begin && SPACES.indexOf(text.charAt(index - 1)) >= 0) {
      index--;
    }
    return index;
  }
}
