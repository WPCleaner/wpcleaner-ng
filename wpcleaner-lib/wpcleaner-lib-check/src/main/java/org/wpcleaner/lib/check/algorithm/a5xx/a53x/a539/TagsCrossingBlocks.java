package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

final class TagsCrossingBlocks {

  private static final char NEW_LINE = '\n';
  private static final String NESTING_CHARACTERS = "{<";
  private static final Set<HtmlTagType> TAGS_LIMITED_TO_A_BLOCK =
      Set.of(
          HtmlTagType.FONT,
          HtmlTagType.S,
          HtmlTagType.SMALL,
          HtmlTagType.SPAN,
          HtmlTagType.SUB,
          HtmlTagType.SUP,
          HtmlTagType.U);

  private final Page page;
  private final List<Element> blocks;
  private final List<? extends Element> listItems;

  TagsCrossingBlocks(final Page page) {
    this.page = page;
    this.listItems = page.analysis().getListItems();
    this.blocks =
        Stream.<Element>concat(listItems.stream(), page.analysis().getParagraphs().stream())
            .toList();
  }

  Optional<CheckError> analyze(final CompleteTagElement tag) {
    if (TAGS_LIMITED_TO_A_BLOCK.stream().noneMatch(tag::is)) {
      return Optional.empty();
    }
    return blocks.stream()
        .filter(block -> block.begin() <= tag.begin() && tag.begin() < block.end())
        .findFirst()
        .filter(block -> block.end() < tag.end())
        .map(block -> createError(tag, suggestClosingInBlock(tag, block)))
        .or(() -> findListStartedInside(tag).map(listItem -> createError(tag, List.of())));
  }

  private Optional<? extends Element> findListStartedInside(final CompleteTagElement tag) {
    final int contentBegin = tag.startTag().end();
    return listItems.stream()
        .filter(item -> item.begin() >= contentBegin && item.begin() < tag.endTag().begin())
        .findFirst()
        .filter(item -> !containsNesting(contentBegin, item.begin()));
  }

  private boolean containsNesting(final int from, final int to) {
    return page.text()
        .substring(from, to)
        .chars()
        .anyMatch(character -> NESTING_CHARACTERS.indexOf(character) >= 0);
  }

  private CheckError createError(
      final CompleteTagElement tag, final List<Replacement> replacements) {
    return new CheckError(CheckAlgorithm539.ERROR_NUMBER, tag.begin(), tag.end(), replacements);
  }

  private List<Replacement> suggestClosingInBlock(
      final CompleteTagElement tag, final Element block) {
    final String text = page.text();
    final int closingBegin = tag.endTag().begin();
    int blockTextEnd = block.end();
    while (text.charAt(blockTextEnd - 1) == NEW_LINE) {
      blockTextEnd--;
    }
    if (blockTextEnd < tag.startTag().end()
        || blockTextEnd >= closingBegin
        || !page.containsOnly(blockTextEnd, closingBegin, String.valueOf(NEW_LINE))) {
      return List.of();
    }
    final String replacement =
        text.substring(tag.begin(), blockTextEnd)
            + text.substring(closingBegin, tag.end())
            + text.substring(blockTextEnd, closingBegin);
    return List.of(new Replacement(replacement, true));
  }
}
