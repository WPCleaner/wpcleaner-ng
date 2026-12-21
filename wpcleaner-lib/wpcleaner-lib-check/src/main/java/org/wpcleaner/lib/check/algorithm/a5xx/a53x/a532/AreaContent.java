package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;

final class AreaContent {

  private static final int UNPAIRED_TAG = -1;
  private static final char APOSTROPHE = '\'';
  private static final char TAG_START = '<';
  private static final String BLANK_CHARACTERS = " \n";
  private static final int ITALIC_LENGTH = 2;
  private static final int BOLD_LENGTH = 3;
  private static final int BOLD_ITALIC_LENGTH = 5;

  private final PageAnalysis analysis;
  private final TagPairing pairing;
  private final TagElement tag;
  private int countBold;
  private int countItalic;
  private boolean contentFound;
  private boolean sameTagFound;
  private boolean unsafe;
  @Nullable private TagElement selfClosingSameTagFound;

  private AreaContent(final PageAnalysis analysis, final TagPairing pairing, final TagElement tag) {
    this.analysis = analysis;
    this.pairing = pairing;
    this.tag = tag;
  }

  static Optional<AreaContent> scanAfter(
      final PageAnalysis analysis, final TagPairing pairing, final TagElement tag, final int end) {
    final AreaContent content = new AreaContent(analysis, pairing, tag);
    return content.scan(end) ? Optional.of(content) : Optional.empty();
  }

  boolean hasContent() {
    return contentFound;
  }

  boolean hasSameTag() {
    return sameTagFound;
  }

  boolean isSafeToClose() {
    return !unsafe && contentFound && isBalanced();
  }

  boolean isBalanced() {
    return countBold % 2 == 0 && countItalic % 2 == 0;
  }

  Optional<TagElement> selfClosingSameTag() {
    return Optional.ofNullable(selfClosingSameTagFound);
  }

  boolean needsFormattingBeforeClosing(final int apostrophes) {
    return (apostrophes == BOLD_ITALIC_LENGTH && isOdd(countBold) && isOdd(countItalic))
        || (apostrophes == BOLD_LENGTH && isOdd(countBold) && !isOdd(countItalic))
        || (apostrophes == ITALIC_LENGTH && !isOdd(countBold) && isOdd(countItalic));
  }

  private static boolean isOdd(final int count) {
    return count % 2 != 0;
  }

  private boolean scan(final int end) {
    final String text = analysis.getText();
    int index = tag.end();
    while (index < end) {
      final char character = text.charAt(index);
      contentFound |= BLANK_CHARACTERS.indexOf(character) < 0;
      int next = index + 1;
      if (character == TAG_START) {
        next = registerTagAt(index);
        if (next < 0) {
          return false;
        }
      } else if (character == APOSTROPHE) {
        next = registerApostrophes(text, index);
      } else if (tag.name().length() > 1 && text.startsWith(tag.name(), index)) {
        unsafe |= !isInsideTimeline(index);
      }
      index = next;
    }
    return true;
  }

  private int registerTagAt(final int index) {
    final Optional<TagElement> found = pairing.findTagBeginningAt(index);
    if (found.isEmpty()) {
      return index + 1;
    }
    if (pairing.isUnpaired(found.get())) {
      return UNPAIRED_TAG;
    }
    registerTag(found.get());
    return found.get().end();
  }

  private boolean isInsideTimeline(final int position) {
    return analysis.getCompleteTags(WikiTagType.TIMELINE).stream()
        .anyMatch(timeline -> timeline.begin() < position && position < timeline.end());
  }

  private void registerTag(final TagElement found) {
    if (found.normalizedName().equals(tag.normalizedName())) {
      if (selfClosingSameTagFound == null && found.kind() == TagKind.SELF_CLOSING) {
        selfClosingSameTagFound = found;
      }
      sameTagFound = true;
    }
  }

  private int registerApostrophes(final String text, final int index) {
    int next = index + 1;
    while (next < text.length() && text.charAt(next) == APOSTROPHE) {
      next++;
    }
    switch (next - index) {
      case 1 -> {}
      case ITALIC_LENGTH -> countItalic++;
      case BOLD_LENGTH -> countBold++;
      case BOLD_ITALIC_LENGTH -> {
        countItalic++;
        countBold++;
      }
      default -> unsafe = true;
    }
    return next;
  }
}
