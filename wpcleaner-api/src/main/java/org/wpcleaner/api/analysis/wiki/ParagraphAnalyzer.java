package org.wpcleaner.api.analysis.wiki;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.paragraph.ParagraphElement;
import org.wpcleaner.api.analysis.preformatted.PreformattedElement;
import org.wpcleaner.api.analysis.table.TableElement;
import org.wpcleaner.api.analysis.title.TitleElement;

final class ParagraphAnalyzer {

  private static final String LIST_PREFIX_CHARACTERS = "*#:;";
  private static final char PREFORMATTED_PREFIX = ' ';
  private static final String HORIZONTAL_RULE = "----";
  private static final String TABLE_BEGIN = "{|";
  private static final String TABLE_END = "|}";
  private static final String TABLE_ROW = "|-";
  private static final String TABLE_CAPTION = "|+";
  private static final String CELL_PREFIX_CHARACTERS = "|!";

  private final String text;
  private final LineAnalyzer lineAnalyzer;
  private final TextContainers containers;
  private final BlockTagMatcher blockTagMatcher;
  private final Set<Integer> titleBegins;
  private final List<ParagraphElement> paragraphs;
  private final List<PreformattedElement> preformattedBlocks;
  private final List<Element> cellBlocks;
  private Block block;
  private int blockBegin;
  private int blockEnd;
  private boolean insideBlockTag;
  private boolean insideTable;

  ParagraphAnalyzer(
      final String text,
      final LineAnalyzer lineAnalyzer,
      final TextContainers containers,
      final BlockTagMatcher blockTagMatcher,
      final List<TitleElement> titles) {
    this.text = text;
    this.lineAnalyzer = lineAnalyzer;
    this.containers = containers;
    this.blockTagMatcher = blockTagMatcher;
    this.titleBegins = titles.stream().map(TitleElement::begin).collect(Collectors.toSet());
    this.paragraphs = new ArrayList<>();
    this.preformattedBlocks = new ArrayList<>();
    this.cellBlocks = new ArrayList<>();
    this.block = Block.NONE;
  }

  List<ParagraphElement> getParagraphs() {
    return paragraphs;
  }

  List<PreformattedElement> getPreformattedBlocks() {
    return preformattedBlocks;
  }

  List<Element> getCellBlocks() {
    return cellBlocks;
  }

  void analyze(final List<TableElement> tables) {
    for (final LineAnalyzer.Line line : lineAnalyzer.getLines()) {
      if (containers.isWholeText(line.container())) {
        analyzeLine(line, tables);
      }
    }
    endBlock();
  }

  private void analyzeLine(final LineAnalyzer.Line line, final List<TableElement> tables) {
    final String content = text.substring(line.contentBegin(), line.end());
    if (content.isBlank() && line.contentBegin() > line.begin()) {
      return;
    }
    updateInsideTable(line, tables);
    if (insideTable && isTableMarkup(content.stripLeading())) {
      endBlock();
      insideBlockTag = !startsCellOrEndsTable(content.stripLeading());
      return;
    }
    if (isOtherBlock(line, content)) {
      endBlock();
      return;
    }
    final BlockTagMatcher.Match blockTagMatch =
        blockTagMatcher.match(line.contentBegin(), line.end());
    if (blockTagMatch == BlockTagMatcher.Match.NONE) {
      analyzeTextLine(line, content);
    } else {
      endBlock();
      insideBlockTag = blockTagMatch == BlockTagMatcher.Match.OPENING;
    }
  }

  private void analyzeTextLine(final LineAnalyzer.Line line, final String content) {
    if (insideBlockTag) {
      endBlock();
    } else if (isPreformatted(content)) {
      extendBlock(Block.PREFORMATTED, line);
    } else if (content.isBlank()) {
      endBlock();
    } else {
      extendBlock(Block.PARAGRAPH, line);
    }
  }

  private void updateInsideTable(final LineAnalyzer.Line line, final List<TableElement> tables) {
    final boolean lineInsideTable =
        tables.stream()
            .anyMatch(table -> table.begin() < line.end() && line.contentBegin() < table.end());
    if (lineInsideTable != insideTable) {
      endBlock();
      insideTable = lineInsideTable;
    }
  }

  private static boolean isTableMarkup(final String content) {
    return content.startsWith(TABLE_BEGIN)
        || (!content.isEmpty() && CELL_PREFIX_CHARACTERS.indexOf(content.charAt(0)) >= 0);
  }

  private static boolean startsCellOrEndsTable(final String content) {
    return content.startsWith(TABLE_END)
        || Stream.of(TABLE_BEGIN, TABLE_ROW, TABLE_CAPTION).noneMatch(content::startsWith);
  }

  private boolean isOtherBlock(final LineAnalyzer.Line line, final String content) {
    return (!content.isEmpty() && LIST_PREFIX_CHARACTERS.indexOf(content.charAt(0)) >= 0)
        || content.startsWith(HORIZONTAL_RULE)
        || titleBegins.contains(line.contentBegin());
  }

  private boolean isPreformatted(final String content) {
    return !content.isEmpty()
        && content.charAt(0) == PREFORMATTED_PREFIX
        && (block == Block.PREFORMATTED || !content.isBlank());
  }

  private void extendBlock(final Block lineBlock, final LineAnalyzer.Line line) {
    if (block != lineBlock) {
      endBlock();
      block = lineBlock;
      blockBegin = line.contentBegin();
    }
    blockEnd = line.end();
  }

  private void endBlock() {
    switch (block) {
      case PARAGRAPH -> addBlock(new ParagraphElement(blockBegin, blockEnd), paragraphs);
      case PREFORMATTED ->
          addBlock(new PreformattedElement(blockBegin, blockEnd), preformattedBlocks);
      case NONE -> {}
    }
    block = Block.NONE;
  }

  private <T extends Element> void addBlock(final T element, final List<T> blocksOutsideTables) {
    if (insideTable) {
      cellBlocks.add(element);
    } else {
      blocksOutsideTables.add(element);
    }
  }

  private enum Block {
    NONE,
    PARAGRAPH,
    PREFORMATTED
  }
}
