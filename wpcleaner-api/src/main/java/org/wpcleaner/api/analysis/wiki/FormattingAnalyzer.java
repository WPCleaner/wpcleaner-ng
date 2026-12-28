package org.wpcleaner.api.analysis.wiki;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.formatting.FormattingMarkup;
import org.wpcleaner.api.analysis.formatting.FormattingType;
import org.wpcleaner.api.analysis.preprocessor.PreprocessorContainer;
import org.wpcleaner.api.analysis.table.TableCaption;
import org.wpcleaner.api.analysis.table.TableCell;
import org.wpcleaner.api.analysis.table.TableElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.api.analysis.template.TemplateParameter;

final class FormattingAnalyzer {

  private static final char APOSTROPHE = '\'';
  private static final char NEW_LINE = '\n';
  private static final char SPACE = ' ';
  private static final char FIRST_NON_ASCII = 0x80;
  private static final char OPAQUE_CHARACTER = '\u007f';
  private static final int OPAQUE_LENGTH = 2;
  private static final int NO_POSITION = -1;
  private static final int INITIAL_LINE_CAPACITY = 64;
  private static final int ITALIC_APOSTROPHES = 2;
  private static final int BOLD_APOSTROPHES = 3;
  private static final int LITERAL_APOSTROPHE_RUN = 4;
  private static final int MAX_FORMATTING_APOSTROPHES = 5;

  private final String text;
  private final List<Area> containers;
  private final Map<Integer, Element> transparentAreas;
  private final Map<Integer, Element> opaqueAreas;
  private final Set<Integer> lineBreaks;
  private final BitSet areaOrLineBreakBegins;
  private final List<FormattingElement> formattings;

  FormattingAnalyzer(
      final String text,
      final PreprocessorContainer preprocessor,
      final List<TagElement> tags,
      final List<TableElement> tables,
      final int contentBegin) {
    this.text = text;
    this.containers = new ArrayList<>();
    this.containers.add(new Area(contentBegin, text.length()));
    Stream.concat(
            preprocessor.getTemplates().stream()
                .flatMap(template -> template.parameters().stream()),
            preprocessor.getFunctions().stream()
                .flatMap(function -> function.parameters().stream()))
        .map(FormattingAnalyzer::toValueArea)
        .forEach(containers::add);
    preprocessor.getCompleteTags().stream()
        .filter(FormattingAnalyzer::hasWikiContent)
        .map(FormattingAnalyzer::toContentArea)
        .forEach(containers::add);
    this.transparentAreas = new HashMap<>();
    preprocessor.getComments().forEach(comment -> addArea(transparentAreas, comment));
    this.opaqueAreas = new HashMap<>();
    Stream.of(
            preprocessor.getCurlyBracketElements(),
            preprocessor.getTags(),
            preprocessor.getCompleteTags(),
            tags)
        .<Element>flatMap(List::stream)
        .forEach(element -> addArea(opaqueAreas, element));
    this.lineBreaks = new HashSet<>();
    tables.stream().flatMap(table -> table.cells().stream()).forEach(this::addCell);
    tables.stream().map(TableElement::caption).filter(Objects::nonNull).forEach(this::addCaption);
    this.areaOrLineBreakBegins = new BitSet(text.length());
    Stream.of(transparentAreas.keySet(), opaqueAreas.keySet(), lineBreaks)
        .flatMap(Set::stream)
        .forEach(areaOrLineBreakBegins::set);
    this.formattings = new ArrayList<>();
  }

  List<FormattingElement> analyze() {
    containers.forEach(this::analyzeContainer);
    formattings.sort(Element.COMPARATOR);
    return List.copyOf(formattings);
  }

  static int countLiteralApostrophes(final int apostrophes) {
    if (apostrophes == LITERAL_APOSTROPHE_RUN) {
      return 1;
    }
    return Math.max(0, apostrophes - MAX_FORMATTING_APOSTROPHES);
  }

  private void addCell(final TableCell cell) {
    lineBreaks.add(cell.begin());
    addArea(opaqueAreas, new Area(cell.begin(), cell.contentBegin()));
  }

  private void addCaption(final TableCaption caption) {
    lineBreaks.add(caption.begin());
    addArea(opaqueAreas, new Area(caption.begin(), caption.contentBegin()));
  }

  private void analyzeContainer(final Area container) {
    VisibleLine line = new VisibleLine();
    int index = container.begin();
    int nextNewLine = NO_POSITION;
    while (index < container.end()) {
      if (nextNewLine < index) {
        nextNewLine = findNextNewLine(index);
      }
      final int plainEnd = findPlainEnd(index, Math.min(nextNewLine, container.end()));
      if (plainEnd > index) {
        line.appendAll(index, plainEnd);
        index = plainEnd;
        continue;
      }
      if (isLineBreak(index) && !line.isEmpty()) {
        formatLine(line, index);
        line = new VisibleLine();
      }
      final Element transparentArea = findArea(transparentAreas, index);
      final Element opaqueArea = findArea(opaqueAreas, index);
      if (transparentArea != null) {
        index = transparentArea.end();
      } else if (opaqueArea != null) {
        line.appendOpaque();
        index = opaqueArea.end();
      } else if (text.charAt(index) == NEW_LINE) {
        formatLine(line, index);
        line = new VisibleLine();
        index++;
      } else {
        line.append(index);
        index++;
      }
    }
    formatLine(line, container.end());
  }

  private int findNextNewLine(final int from) {
    final int newLine = text.indexOf(NEW_LINE, from);
    return newLine < 0 ? text.length() : newLine;
  }

  private int findPlainEnd(final int from, final int end) {
    final int nextAreaOrLineBreak = areaOrLineBreakBegins.nextSetBit(from);
    return nextAreaOrLineBreak < 0 ? end : Math.min(nextAreaOrLineBreak, end);
  }

  private boolean isLineBreak(final int index) {
    return areaOrLineBreakBegins.get(index) && lineBreaks.contains(index);
  }

  private @Nullable Element findArea(final Map<Integer, Element> areas, final int index) {
    return areaOrLineBreakBegins.get(index) ? areas.get(index) : null;
  }

  private void formatLine(final VisibleLine line, final int lineEnd) {
    if (line.hasApostropheRun()) {
      new LineFormatter(line, lineEnd).analyze();
    }
  }

  private static void addArea(final Map<Integer, Element> areas, final Element area) {
    areas.merge(
        area.begin(), area, (existing, added) -> existing.end() >= added.end() ? existing : added);
  }

  private static Area toValueArea(final TemplateParameter parameter) {
    return new Area(parameter.end() - parameter.value().length(), parameter.end());
  }

  private static boolean hasWikiContent(final CompleteTagElement completeTag) {
    return completeTag.startTag().type().map(TagType::hasWikiContent).orElse(false);
  }

  private static Area toContentArea(final CompleteTagElement completeTag) {
    final int contentBegin = completeTag.startTag().end();
    final int contentEnd = completeTag.endTag().begin();
    return new Area(contentBegin, contentEnd);
  }

  private final class VisibleLine {

    private int[] positions = new int[INITIAL_LINE_CAPACITY];
    private int size;
    private boolean apostropheRun;

    private boolean isEmpty() {
      return size == 0;
    }

    private boolean hasApostropheRun() {
      return apostropheRun;
    }

    private void append(final int position) {
      apostropheRun |= isApostrophe(position) && size > 0 && isApostrophe(positions[size - 1]);
      add(position);
    }

    private void appendAll(final int begin, final int end) {
      for (int position = begin; position < end; position++) {
        append(position);
      }
    }

    private boolean isApostrophe(final int position) {
      return position != NO_POSITION && text.charAt(position) == APOSTROPHE;
    }

    private void appendOpaque() {
      for (int count = 0; count < OPAQUE_LENGTH; count++) {
        add(NO_POSITION);
      }
    }

    private void add(final int position) {
      if (size == positions.length) {
        positions = Arrays.copyOf(positions, size * 2);
      }
      positions[size] = position;
      size++;
    }

    private List<ApostropheRun> split() {
      final String visibleText = buildVisibleText();
      final List<ApostropheRun> runs = new ArrayList<>();
      int precedingBegin = 0;
      int index = 0;
      while (index < visibleText.length()) {
        final int runEnd = findRunEnd(visibleText, index);
        if (runEnd - index >= ITALIC_APOSTROPHES) {
          final int markupBegin = index + countLiteralApostrophes(runEnd - index);
          runs.add(
              new ApostropheRun(
                  visibleText.substring(precedingBegin, markupBegin),
                  Arrays.stream(positions, markupBegin, runEnd).boxed().toList()));
          precedingBegin = runEnd;
          index = runEnd;
        } else {
          index++;
        }
      }
      return runs;
    }

    private String buildVisibleText() {
      final StringBuilder visibleText = new StringBuilder(size);
      for (int index = 0; index < size; index++) {
        final int position = positions[index];
        visibleText.append(position == NO_POSITION ? OPAQUE_CHARACTER : text.charAt(position));
      }
      return visibleText.toString();
    }

    private static int findRunEnd(final String visibleText, final int begin) {
      int index = begin;
      while (index < visibleText.length() && visibleText.charAt(index) == APOSTROPHE) {
        index++;
      }
      return index;
    }
  }

  private record ApostropheRun(String precedingText, List<Integer> apostrophes) {

    private int size() {
      return apostrophes.size();
    }

    private boolean isPrecededBySpace() {
      return !precedingText.isEmpty() && lastPrecedingCharacter() == SPACE;
    }

    private boolean isPrecededBySingleLetter() {
      final int length = precedingText.length();
      return length >= 2
          && lastPrecedingCharacter() != SPACE
          && lastPrecedingCharacter() < FIRST_NON_ASCII
          && precedingText.charAt(length - 2) == SPACE;
    }

    private char lastPrecedingCharacter() {
      return precedingText.charAt(precedingText.length() - 1);
    }

    private ApostropheRun withFirstApostropheLiteral() {
      return new ApostropheRun(
          precedingText + APOSTROPHE, List.copyOf(apostrophes.subList(1, apostrophes.size())));
    }

    private FormattingMarkup markup(final int from, final int to) {
      return new FormattingMarkup(apostrophes.get(from), apostrophes.get(to - 1) + 1);
    }
  }

  private final class LineFormatter {

    private final List<ApostropheRun> runs;
    private final int lineEnd;
    private final Map<FormattingType, FormattingMarkup> openings;

    private LineFormatter(final VisibleLine line, final int lineEnd) {
      this.runs = new ArrayList<>(line.split());
      this.lineEnd = lineEnd;
      this.openings = new EnumMap<>(FormattingType.class);
    }

    private void analyze() {
      fixOddCounts();
      int index = 0;
      while (index < runs.size()) {
        final ApostropheRun run = runs.get(index);
        if (run.size() == MAX_FORMATTING_APOSTROPHES && openings.isEmpty()) {
          if (index + 1 < runs.size()) {
            analyzeRunAfterBoth(run, runs.get(index + 1));
          } else {
            openBothAtLineEnd(run);
          }
          index += 2;
        } else {
          analyzeRun(run);
          index++;
        }
      }
      closeLine();
    }

    private void fixOddCounts() {
      final long italics = runs.stream().filter(run -> run.size() != BOLD_APOSTROPHES).count();
      final long bolds = runs.stream().filter(run -> run.size() != ITALIC_APOSTROPHES).count();
      if (italics % 2 == 1 && bolds % 2 == 1) {
        findBoldToShorten()
            .ifPresent(index -> runs.set(index, runs.get(index).withFirstApostropheLiteral()));
      }
    }

    private Optional<Integer> findBoldToShorten() {
      final List<Integer> bolds =
          IntStream.range(0, runs.size())
              .filter(index -> runs.get(index).size() == BOLD_APOSTROPHES)
              .boxed()
              .toList();
      return findFirstBold(bolds, ApostropheRun::isPrecededBySingleLetter)
          .or(() -> findFirstBold(bolds, run -> !run.isPrecededBySpace()))
          .or(() -> bolds.stream().findFirst());
    }

    private Optional<Integer> findFirstBold(
        final List<Integer> bolds, final Predicate<ApostropheRun> condition) {
      return bolds.stream().filter(index -> condition.test(runs.get(index))).findFirst();
    }

    private void analyzeRun(final ApostropheRun run) {
      if (run.size() == ITALIC_APOSTROPHES) {
        toggle(FormattingType.ITALIC, run.markup(0, ITALIC_APOSTROPHES));
      } else if (run.size() == BOLD_APOSTROPHES) {
        toggle(FormattingType.BOLD, run.markup(0, BOLD_APOSTROPHES));
      } else {
        analyzeFiveApostrophes(run);
      }
    }

    private void analyzeFiveApostrophes(final ApostropheRun run) {
      if (openings.size() == FormattingType.values().length) {
        closeBoth(run);
      } else if (openings.containsKey(FormattingType.BOLD)) {
        toggle(FormattingType.BOLD, run.markup(0, BOLD_APOSTROPHES));
        toggle(FormattingType.ITALIC, run.markup(BOLD_APOSTROPHES, MAX_FORMATTING_APOSTROPHES));
      } else {
        toggle(FormattingType.ITALIC, run.markup(0, ITALIC_APOSTROPHES));
        toggle(FormattingType.BOLD, run.markup(ITALIC_APOSTROPHES, MAX_FORMATTING_APOSTROPHES));
      }
    }

    private void analyzeRunAfterBoth(final ApostropheRun both, final ApostropheRun run) {
      if (run.size() == ITALIC_APOSTROPHES) {
        openings.put(FormattingType.BOLD, both.markup(0, BOLD_APOSTROPHES));
        openings.put(
            FormattingType.ITALIC, both.markup(BOLD_APOSTROPHES, MAX_FORMATTING_APOSTROPHES));
        toggle(FormattingType.ITALIC, run.markup(0, ITALIC_APOSTROPHES));
      } else {
        openings.put(FormattingType.ITALIC, both.markup(0, ITALIC_APOSTROPHES));
        openings.put(
            FormattingType.BOLD, both.markup(ITALIC_APOSTROPHES, MAX_FORMATTING_APOSTROPHES));
        if (run.size() == BOLD_APOSTROPHES) {
          toggle(FormattingType.BOLD, run.markup(0, BOLD_APOSTROPHES));
        } else {
          closeBoth(run);
        }
      }
    }

    private void openBothAtLineEnd(final ApostropheRun both) {
      openings.put(FormattingType.BOLD, both.markup(0, BOLD_APOSTROPHES));
      openings.put(
          FormattingType.ITALIC, both.markup(BOLD_APOSTROPHES, MAX_FORMATTING_APOSTROPHES));
    }

    private void closeBoth(final ApostropheRun run) {
      if (isItalicInsideBold()) {
        toggle(FormattingType.ITALIC, run.markup(0, ITALIC_APOSTROPHES));
        toggle(FormattingType.BOLD, run.markup(ITALIC_APOSTROPHES, MAX_FORMATTING_APOSTROPHES));
      } else {
        toggle(FormattingType.BOLD, run.markup(0, BOLD_APOSTROPHES));
        toggle(FormattingType.ITALIC, run.markup(BOLD_APOSTROPHES, MAX_FORMATTING_APOSTROPHES));
      }
    }

    private boolean isItalicInsideBold() {
      final FormattingMarkup italic = openings.get(FormattingType.ITALIC);
      final FormattingMarkup bold = openings.get(FormattingType.BOLD);
      return italic != null && bold != null && italic.begin() > bold.begin();
    }

    private void toggle(final FormattingType type, final FormattingMarkup markup) {
      final FormattingMarkup opening = openings.remove(type);
      if (opening == null) {
        openings.put(type, markup);
      } else {
        formattings.add(new FormattingElement(type, opening, markup, markup.end()));
      }
    }

    private void closeLine() {
      openings.forEach(
          (type, opening) -> formattings.add(new FormattingElement(type, opening, null, lineEnd)));
    }
  }
}
