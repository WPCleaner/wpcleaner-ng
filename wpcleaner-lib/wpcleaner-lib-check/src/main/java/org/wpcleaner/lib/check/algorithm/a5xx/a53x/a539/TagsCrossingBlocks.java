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
import org.wpcleaner.api.analysis.preformatted.PreformattedElement;
import org.wpcleaner.api.analysis.table.TableElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.InnermostFinder;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;

final class TagsCrossingBlocks {

  private static final String NESTING_CHARACTERS = "{<";
  private static final char NEW_LINE = '\n';
  private static final Set<HtmlTagType> OTHER_TAGS_LIMITED_TO_A_BLOCK =
      Set.of(HtmlTagType.SPAN, HtmlTagType.SUB, HtmlTagType.SUP);

  private final Page page;
  private final List<? extends Element> listItems;
  private final InnermostFinder<Element> blocks;
  private final InnermostFinder<Element> cellBlocks;
  private final InnermostFinder<TableElement> tables;
  private final InnermostFinder<TemplateElement> templates;
  private final InnermostFinder<Link> links;

  TagsCrossingBlocks(final Page page) {
    this.page = page;
    this.listItems = page.analysis().getListItems();
    this.blocks =
        new InnermostFinder<>(
            Stream.<List<? extends Element>>of(
                    listItems,
                    page.analysis().getParagraphs(),
                    page.analysis().getPreformattedBlocks())
                .<Element>flatMap(List::stream)
                .toList());
    this.cellBlocks = new InnermostFinder<>(page.analysis().getCellBlocks());
    this.tables = new InnermostFinder<>(page.analysis().getTables());
    this.templates = new InnermostFinder<>(page.analysis().getTemplates());
    this.links = new InnermostFinder<>(page.links());
  }

  Optional<CheckError> analyze(final CompleteTagElement tag) {
    if (!isLimitedToABlock(tag)) {
      return Optional.empty();
    }
    if (!containsNewLine(tag)) {
      return findCrossing(tag);
    }
    if (!containsNewLineOutsideLinks(tag.contentBegin(), tag.contentEnd())) {
      return Optional.empty();
    }
    if (FormattingTags.contains(tag.startTag())) {
      return findCrossing(tag).or(() -> findCrossingWithoutBlock(tag)).or(() -> findList(tag));
    }
    return findCrossing(tag)
        .filter(error -> !isInsidePreformattedBlock(tag))
        .or(() -> findList(tag));
  }

  private static boolean isLimitedToABlock(final CompleteTagElement tag) {
    return FormattingTags.contains(tag.startTag())
        || OTHER_TAGS_LIMITED_TO_A_BLOCK.stream().anyMatch(tag::is);
  }

  private boolean containsNewLine(final CompleteTagElement tag) {
    final int newLine = page.text().indexOf(NEW_LINE, tag.contentBegin());
    return newLine >= 0 && newLine < tag.contentEnd();
  }

  private boolean isInsidePreformattedBlock(final CompleteTagElement tag) {
    return blocks.find(tag.begin()).filter(PreformattedElement.class::isInstance).isPresent();
  }

  private Optional<CheckError> findCrossing(final CompleteTagElement tag) {
    return blocks
        .find(tag.begin())
        .filter(block -> block.end() < tag.end())
        .map(block -> createError(tag, suggestClosingBefore(tag, block.end())));
  }

  private Optional<CheckError> findCrossingWithoutBlock(final CompleteTagElement tag) {
    final Optional<Element> openingBlock = findEnclosing(tag.begin());
    if (beginOf(openingBlock).equals(beginOf(findEnclosing(tag.contentEnd())))
        || templates.find(tag.begin()).isPresent()
        || !isInsideOneCellOrOutsideTables(tag)) {
      return Optional.empty();
    }
    final int blockEnd =
        openingBlock.map(Element::end).orElseGet(() -> page.text().indexOf(NEW_LINE, tag.begin()));
    return Optional.of(createError(tag, suggestClosingBefore(tag, blockEnd)));
  }

  private Optional<Element> findEnclosing(final int index) {
    return blocks.find(index).or(() -> cellBlocks.find(index));
  }

  private static Optional<Integer> beginOf(final Optional<? extends Element> element) {
    return element.map(Element::begin);
  }

  private boolean isInsideOneCellOrOutsideTables(final CompleteTagElement tag) {
    final Optional<TableElement> table = tables.find(tag.begin());
    return beginOf(table).equals(beginOf(tables.find(tag.contentEnd())))
        && table.map(element -> isInsideOneCell(tag, element)).orElse(true);
  }

  private static boolean isInsideOneCell(final CompleteTagElement tag, final TableElement table) {
    return table.cells().stream()
        .anyMatch(cell -> cell.contentBegin() <= tag.begin() && tag.contentEnd() <= cell.end());
  }

  private Optional<CheckError> findList(final CompleteTagElement tag) {
    final int contentBegin = tag.contentBegin();
    return listItems.stream()
        .filter(item -> item.begin() >= contentBegin && item.begin() < tag.contentEnd())
        .findFirst()
        .filter(item -> !containsNesting(contentBegin, item.begin()))
        .map(item -> createError(tag, List.of()));
  }

  private boolean containsNewLineOutsideLinks(final int from, final int to) {
    int newLine = page.text().indexOf(NEW_LINE, from);
    while (newLine >= 0 && newLine < to) {
      final Optional<Link> link = links.find(newLine).filter(element -> element.begin() >= from);
      if (link.isEmpty()) {
        return true;
      }
      newLine = page.text().indexOf(NEW_LINE, link.get().end());
    }
    return false;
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

  private List<Replacement> suggestClosingBefore(final CompleteTagElement tag, final int blockEnd) {
    final String text = page.text();
    final int closingBegin = tag.contentEnd();
    final int blockTextEnd = SkippedCharacters.NEW_LINES.backward(text, blockEnd);
    if (blockTextEnd < tag.contentBegin()
        || blockTextEnd >= closingBegin
        || !page.containsOnly(blockTextEnd, closingBegin, SkippedCharacters.NEW_LINES)) {
      return List.of();
    }
    final String replacement =
        text.substring(tag.begin(), blockTextEnd)
            + text.substring(closingBegin, tag.end())
            + text.substring(blockTextEnd, closingBegin);
    return List.of(new Replacement(replacement, true));
  }
}
