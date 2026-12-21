package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.table.TableCell;
import org.wpcleaner.api.analysis.table.TableElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;
import org.wpcleaner.lib.check.algorithm.TextLines;

final class TagContexts {

  private static final char LIST_ITEM_PREFIX = '*';
  private static final int LINK_END_LENGTH = "]]".length();
  private static final Set<TagType> LINK_TEXT_TYPES = Set.of(HtmlTagType.FONT, HtmlTagType.SPAN);
  private static final Set<TagType> IMAGE_DESCRIPTION_TYPES =
      Set.of(
          HtmlTagType.BIG,
          HtmlTagType.CENTER,
          HtmlTagType.FONT,
          HtmlTagType.SMALL,
          HtmlTagType.SPAN);
  private static final Set<TagType> TABLE_CELL_TYPES =
      Set.of(
          HtmlTagType.ABBR,
          HtmlTagType.BIG,
          HtmlTagType.CENTER,
          HtmlTagType.CODE,
          HtmlTagType.DIV,
          HtmlTagType.FONT,
          HtmlTagType.S,
          HtmlTagType.SMALL,
          HtmlTagType.SPAN,
          HtmlTagType.SUB,
          HtmlTagType.TT);
  private static final Set<TagType> LIST_ITEM_TYPES =
      Set.of(HtmlTagType.FONT, HtmlTagType.SMALL, HtmlTagType.SPAN);
  private static final Set<TagType> HEADING_TYPES =
      Set.of(
          HtmlTagType.H1,
          HtmlTagType.H2,
          HtmlTagType.H3,
          HtmlTagType.H4,
          HtmlTagType.H5,
          HtmlTagType.H6,
          HtmlTagType.H7,
          HtmlTagType.H8,
          HtmlTagType.H9);
  private static final Set<TagType> TEMPLATE_PARAMETER_TYPES =
      Set.of(HtmlTagType.CENTER, HtmlTagType.DIV, HtmlTagType.FONT, HtmlTagType.SMALL);

  private final PageAnalysis analysis;
  private final TagPairing pairing;
  private final String text;

  TagContexts(final PageAnalysis analysis, final TagPairing pairing) {
    this.analysis = analysis;
    this.pairing = pairing;
    this.text = analysis.getText();
  }

  Stream<Supplier<Optional<TagArea>>> of(final TagElement tag) {
    return Stream.of(
        () -> linkText(tag),
        () -> imageDescription(tag),
        () -> tableCell(tag),
        () -> listItem(tag),
        () -> heading(tag),
        () -> templateParameter(tag));
  }

  private static boolean isOneOf(final TagElement tag, final Set<TagType> types) {
    return types.stream().anyMatch(tag::is);
  }

  private Optional<TagArea> linkText(final TagElement tag) {
    if (!isOneOf(tag, LINK_TEXT_TYPES)) {
      return Optional.empty();
    }
    return innermost(analysis.getInternalLinks().stream().filter(link -> contains(link, tag)))
        .filter(link -> link.text() != null)
        .filter(link -> isAtBeginOfLinkText(link, tag))
        .map(
            link ->
                TagArea.of(tag, tag.begin(), link.end() - LINK_END_LENGTH, AloneAction.NOTHING));
  }

  private boolean isAtBeginOfLinkText(final InternalLinkElement link, final TagElement tag) {
    final String linkText = link.text();
    if (linkText == null) {
      return false;
    }
    final int textBegin = link.end() - LINK_END_LENGTH - linkText.length();
    return tag.begin() >= textBegin
        && SkippedCharacters.SPACES.backward(text, textBegin, tag.begin()) <= textBegin;
  }

  private Optional<TagArea> imageDescription(final TagElement tag) {
    if (!isOneOf(tag, IMAGE_DESCRIPTION_TYPES)) {
      return Optional.empty();
    }
    return innermost(analysis.getImages().stream().filter(image -> contains(image, tag)))
        .flatMap(ImageElement::findCaption)
        .filter(caption -> caption.begin() <= tag.begin() && tag.end() <= caption.end())
        .map(caption -> TagArea.of(tag, caption.begin(), caption.end(), AloneAction.DELETE));
  }

  private Optional<TagArea> tableCell(final TagElement tag) {
    if (!isOneOf(tag, TABLE_CELL_TYPES)) {
      return Optional.empty();
    }
    return innermost(analysis.getTables().stream().filter(table -> contains(table, tag)))
        .flatMap(table -> findCell(table, tag))
        .map(cell -> TagArea.of(tag, cell.contentBegin(), cell.end(), AloneAction.DELETE));
  }

  private static Optional<TableCell> findCell(final TableElement table, final TagElement tag) {
    return table.rows().stream()
        .flatMap(row -> row.cells().stream())
        .filter(cell -> cell.begin() <= tag.begin() && tag.end() <= cell.end())
        .min(Comparator.comparingInt(cell -> cell.end() - cell.begin()));
  }

  private Optional<TagArea> listItem(final TagElement tag) {
    if (!isOneOf(tag, LIST_ITEM_TYPES)) {
      return Optional.empty();
    }
    final int lineBegin = text.lastIndexOf('\n', tag.begin() - 1) + 1;
    final int lineEnd = TextLines.findLineEnd(text, tag.end());
    if (text.charAt(lineBegin) != LIST_ITEM_PREFIX
        || text.substring(tag.end(), lineEnd).isBlank()) {
      return Optional.empty();
    }
    return Optional.of(new TagArea(tag, tag.begin(), lineEnd, false, AloneAction.NOTHING));
  }

  private Optional<TagArea> heading(final TagElement tag) {
    if (!isOneOf(tag, HEADING_TYPES)) {
      return Optional.empty();
    }
    final int afterSpaces = SkippedCharacters.SPACES.forward(text, tag.end());
    if (afterSpaces < text.length() && text.charAt(afterSpaces) != '\n') {
      return Optional.empty();
    }
    final int lineBegin = text.lastIndexOf('\n', tag.begin() - 1) + 1;
    return pairing.tagsWithin(lineBegin, tag.begin()).stream()
        .filter(other -> other.begin() == lineBegin && other.kind() == TagKind.START)
        .filter(other -> other.normalizedName().equals(tag.normalizedName()))
        .findFirst()
        .map(first -> TagArea.of(tag, first.begin(), tag.end(), AloneAction.NOTHING));
  }

  private Optional<TagArea> templateParameter(final TagElement tag) {
    if (!isOneOf(tag, TEMPLATE_PARAMETER_TYPES)) {
      return Optional.empty();
    }
    return innermost(analysis.getTemplates().stream().filter(template -> contains(template, tag)))
        .flatMap(
            template ->
                findParameter(template, tag).map(parameter -> area(template, parameter, tag)));
  }

  private static Optional<TemplateParameter> findParameter(
      final TemplateElement template, final TagElement tag) {
    return template.parameters().stream()
        .filter(parameter -> parameter.begin() <= tag.begin() && tag.end() <= parameter.end())
        .findFirst();
  }

  private TagArea area(
      final TemplateElement template, final TemplateParameter parameter, final TagElement tag) {
    final int valueBegin = parameter.end() - parameter.value().length();
    return new TagArea(
        tag,
        valueBegin,
        parameter.end(),
        !hasUnpairedEndTagOfSameName(template, tag),
        AloneAction.NOTHING);
  }

  private boolean hasUnpairedEndTagOfSameName(
      final TemplateElement template, final TagElement tag) {
    return pairing.tagsWithin(template.begin(), template.end()).stream()
        .anyMatch(
            other ->
                other.kind() == TagKind.END
                    && pairing.isUnpaired(other)
                    && other.normalizedName().equals(tag.normalizedName()));
  }

  private static boolean contains(final Element element, final TagElement tag) {
    return element.begin() < tag.begin() && tag.end() <= element.end();
  }

  private static <T extends Element> Optional<T> innermost(final Stream<T> elements) {
    return elements.max(Comparator.comparingInt(Element::begin));
  }
}
