package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.lib.check.CheckError;

final class BlocksInsideTags {

  private static final String NEW_LINE = "\n";
  private static final Pattern POSSIBLE_BLOCK = Pattern.compile("<[a-zA-Z]|\\[\\[");
  private static final Pattern FORMATTING =
      Pattern.compile(
          "'|</?(?:b|big|code|em|font|i|s|small|strike|strong|tt|u)(?:\\s[^<>]*)?/?>",
          Pattern.CASE_INSENSITIVE);

  private final Page page;

  BlocksInsideTags(final Page page) {
    this.page = page;
  }

  Optional<CheckError> analyze(final CompleteTagElement tag) {
    return Optional.of(tag)
        .filter(element -> FormattingTags.contains(element.startTag()))
        .filter(this::mayContainBlock)
        .filter(this::mixesBlocksAndText)
        .map(
            element ->
                new CheckError(
                    CheckAlgorithm539.ERROR_NUMBER, element.begin(), element.end(), List.of()));
  }

  private boolean mayContainBlock(final CompleteTagElement tag) {
    return POSSIBLE_BLOCK.matcher(page.text()).region(tag.contentBegin(), tag.contentEnd()).find();
  }

  private boolean mixesBlocksAndText(final CompleteTagElement tag) {
    final ContentParts contentParts = ContentParts.of(page.analysis());
    final List<ContentPart> parts =
        contentParts.listOutermost(tag.contentBegin(), tag.contentEnd());
    final List<ContentPart> blocks =
        parts.stream().filter(part -> part.is(ContentPart.Kind.BLOCK)).toList();
    return !blocks.isEmpty()
        && !contentParts.isInsideContainer(tag.begin())
        && (parts.stream().anyMatch(part -> part.is(ContentPart.Kind.INLINE))
            || containsText(tag.contentBegin(), tag.contentEnd(), parts)
            || containsNewLine(tag.contentBegin(), blocks.getFirst().begin(), parts)
            || containsNewLine(blocks.getLast().end(), tag.contentEnd(), parts));
  }

  private boolean containsText(final int begin, final int end, final List<ContentPart> parts) {
    return !FORMATTING.matcher(textOutside(begin, end, parts)).replaceAll("").isBlank();
  }

  private boolean containsNewLine(final int begin, final int end, final List<ContentPart> parts) {
    return textOutside(begin, end, parts).contains(NEW_LINE);
  }

  private String textOutside(final int begin, final int end, final List<ContentPart> parts) {
    final StringBuilder outside = new StringBuilder();
    int index = begin;
    for (final ContentPart part : parts) {
      if (part.begin() >= begin && part.end() <= end) {
        outside.append(page.text(), index, part.begin());
        index = part.end();
      }
    }
    return outside.append(page.text(), index, end).toString();
  }
}
