package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a541;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.table.TableCell;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

final class CenterSuggestions {

  private static final String CENTERED_TEXT = "text-align: center";
  private static final String ALIGN_ATTRIBUTE = "align";
  private static final String ALIGNMENT_PROPERTY = "text-align";
  private static final String CENTERED_CELL = " align=\"center\"";
  private static final String CELL_OPTIONS_END = "|";
  private static final String CELL_SEPARATORS = "|!";
  private static final char PIPE = '|';
  private static final String ELIDED_CONTENT = "...";

  private final PageAnalysis analysis;
  private final List<ReplacementTemplate> templates;

  CenterSuggestions(final PageAnalysis analysis, final List<ReplacementTemplate> templates) {
    this.analysis = analysis;
    this.templates = templates;
  }

  CheckError toError(final CompleteTagElement tag) {
    final TagRewriting rewriting = new TagRewriting(analysis.getText(), tag);
    return galleryError(tag, rewriting)
        .or(() -> cellError(tag, rewriting))
        .orElseGet(() -> defaultError(tag, rewriting));
  }

  private Optional<CheckError> galleryError(
      final CompleteTagElement tag, final TagRewriting rewriting) {
    final String content = rewriting.content();
    final String stripped = content.strip();
    final int strippedBegin = tag.startTag().end() + content.indexOf(stripped);
    final boolean onlyGallery =
        tag.startTag().attributes().isEmpty()
            && analysis.getGalleries().stream()
                .anyMatch(
                    gallery ->
                        gallery.begin() == strippedBegin
                            && gallery.end() == strippedBegin + stripped.length());
    return Optional.of(tag)
        .filter(_ -> onlyGallery)
        .map(
            _ ->
                error(
                    tag.begin(),
                    tag.end(),
                    List.of(
                        new Replacement(
                            content, GT._T("Remove %s tags", tag.startTag().name()), true))));
  }

  private Optional<CheckError> cellError(
      final CompleteTagElement tag, final TagRewriting rewriting) {
    if (!tag.startTag().attributes().isEmpty()) {
      return Optional.empty();
    }
    return findCell(tag)
        .filter(cell -> isOnlyContent(cell, tag) && !isAligned(cell))
        .flatMap(
            cell ->
                centeredCellStart(cell)
                    .map(
                        start ->
                            error(
                                cell.begin(),
                                tag.end(),
                                List.of(centeredCell(start, cell, tag, rewriting)))));
  }

  private Replacement centeredCell(
      final String start,
      final TableCell cell,
      final CompleteTagElement tag,
      final TagRewriting rewriting) {
    final String beforeTag = analysis.getText().substring(cell.contentBegin(), tag.begin());
    final String spacing = beforeTag.isEmpty() ? " " : beforeTag;
    return new Replacement(
        start + spacing + rewriting.content(), start + " " + ELIDED_CONTENT, true);
  }

  private Optional<TableCell> findCell(final Element element) {
    return analysis.getTables().stream()
        .flatMap(table -> table.rows().stream())
        .flatMap(row -> row.cells().stream())
        .filter(cell -> cell.contentBegin() <= element.begin() && element.end() <= cell.end())
        .max(Comparator.comparingInt(TableCell::begin));
  }

  private boolean isOnlyContent(final TableCell cell, final Element element) {
    return analysis.getText().substring(cell.contentBegin(), element.begin()).isBlank()
        && analysis.getText().substring(element.end(), cell.end()).isBlank();
  }

  private static boolean isAligned(final TableCell cell) {
    return cell.attributes().stream().anyMatch(CenterSuggestions::isAlignment);
  }

  private static boolean isAlignment(final TagAttribute attribute) {
    final String value = attribute.value();
    return ALIGN_ATTRIBUTE.equalsIgnoreCase(attribute.name())
        || (TagRewriting.isStyle(attribute) && value != null && value.contains(ALIGNMENT_PROPERTY));
  }

  private Optional<String> centeredCellStart(final TableCell cell) {
    final String start =
        analysis.getText().substring(cell.begin(), cell.contentBegin()).stripTrailing();
    int separatorLength = 0;
    while (separatorLength < start.length()
        && CELL_SEPARATORS.indexOf(start.charAt(separatorLength)) >= 0) {
      separatorLength++;
    }
    if (separatorLength == start.length()) {
      return Optional.of(start + CENTERED_CELL + " " + CELL_OPTIONS_END);
    }
    if (!cell.attributes().isEmpty() && start.endsWith(CELL_OPTIONS_END)) {
      final String options = start.substring(0, start.length() - 1).stripTrailing();
      return Optional.of(options + CENTERED_CELL + " " + CELL_OPTIONS_END);
    }
    return Optional.empty();
  }

  private CheckError defaultError(final CompleteTagElement tag, final TagRewriting rewriting) {
    final boolean templateSafe =
        tag.startTag().attributes().isEmpty() && !hasBarePipe(tag, rewriting.content());
    final List<Replacement> replacements = new ArrayList<>();
    templates.forEach(
        template -> replacements.add(template.replacement(rewriting.content(), templateSafe)));
    final String divName = HtmlTagType.DIV.getNormalizedName();
    replacements.add(
        new Replacement(
            rewriting.styled(divName, List.of(CENTERED_TEXT), tag.startTag().attributes()),
            TagRewriting.startTag(divName, CENTERED_TEXT + ";")
                + ELIDED_CONTENT
                + TagRewriting.endTag(divName),
            false));
    return error(tag.begin(), tag.end(), replacements);
  }

  private boolean hasBarePipe(final CompleteTagElement tag, final String content) {
    final List<Element> containers = new ArrayList<>(analysis.getInternalLinks());
    containers.addAll(analysis.getImages());
    containers.addAll(analysis.getTemplates());
    final int contentBegin = tag.startTag().end();
    return IntStream.range(0, content.length())
        .filter(index -> content.charAt(index) == PIPE)
        .map(index -> contentBegin + index)
        .anyMatch(
            position ->
                containers.stream()
                    .noneMatch(
                        container ->
                            contentBegin <= container.begin()
                                && container.begin() <= position
                                && position < container.end()));
  }

  private static CheckError error(
      final int begin, final int end, final List<Replacement> replacements) {
    return new CheckError(CheckAlgorithm541.ALGORITHM_NUMBER, begin, end, replacements);
  }
}
