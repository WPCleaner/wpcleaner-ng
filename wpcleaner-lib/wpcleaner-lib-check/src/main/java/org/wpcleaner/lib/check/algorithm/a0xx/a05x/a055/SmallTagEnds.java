package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a055;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.table.TableCell;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;

final class SmallTagEnds {

  private static final char LINE_END = '\n';
  private static final String TRAILING_CHARACTERS = " \n";
  private static final String GALLERY_FORBIDDEN_CHARACTERS = "|<{";
  private static final String PUNCTUATION_BEFORE_REFERENCE = "},.;:!";

  private final PageAnalysis analysis;
  private final String text;
  private final List<TagElement> smallTags;
  private final Map<Integer, Integer> curlyBracketEnds;
  private final Map<Integer, Integer> breakBegins;
  private final Map<Integer, Integer> referenceBegins;

  SmallTagEnds(final PageAnalysis analysis, final List<TagElement> smallTags) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.smallTags = smallTags;
    this.curlyBracketEnds =
        Stream.concat(analysis.getTemplates().stream(), analysis.getFunctions().stream())
            .collect(Collectors.toMap(Element::begin, Element::end, Math::max));
    this.breakBegins =
        analysis.getTags().stream()
            .filter(tag -> tag.type().filter(HtmlTagType.BR::equals).isPresent())
            .collect(Collectors.toMap(TagElement::end, TagElement::begin, Math::min));
    this.referenceBegins =
        Stream.concat(
                analysis.getCompleteTags().stream()
                    .filter(completeTag -> isReference(completeTag.startTag())),
                analysis.getTags().stream()
                    .filter(tag -> tag.kind() == TagKind.SELF_CLOSING && isReference(tag)))
            .collect(Collectors.toMap(Element::end, Element::begin, Math::min));
  }

  Optional<Integer> find(final TagElement tag) {
    return Stream.of(findEndInTable(tag), findEndInTemplate(tag), findEndInGallery(tag))
        .flatMap(Optional::stream)
        .min(Integer::compare)
        .filter(end -> smallTags.stream().noneMatch(other -> isBetween(other, tag.end(), end)))
        .map(end -> restrict(tag, end))
        .filter(end -> end > tag.end());
  }

  private Optional<Integer> findEndInTable(final TagElement tag) {
    return analysis.getTables().stream()
        .flatMap(table -> table.rows().stream())
        .flatMap(row -> row.cells().stream())
        .filter(cell -> cell.contentBegin() <= tag.begin() && tag.end() <= cell.end())
        .max(Comparator.comparingInt(TableCell::begin))
        .map(cell -> findLineEnd(tag.end(), cell.end()));
  }

  private int findLineEnd(final int begin, final int end) {
    int index = begin;
    while (index < end && text.charAt(index) != LINE_END) {
      index = Math.max(index + 1, curlyBracketEnds.getOrDefault(index, index + 1));
    }
    return Math.min(index, end);
  }

  private Optional<Integer> findEndInTemplate(final TagElement tag) {
    return analysis.getTemplates().stream()
        .filter(template -> template.begin() < tag.begin() && tag.end() < template.end())
        .max(Comparator.comparingInt(TemplateElement::begin))
        .flatMap(
            template ->
                template.parameters().stream()
                    .filter(
                        parameter ->
                            parameter.begin() <= tag.begin() && tag.end() <= parameter.end())
                    .findFirst())
        .map(TemplateParameter::end);
  }

  private Optional<Integer> findEndInGallery(final TagElement tag) {
    if (analysis.getGalleries().stream().noneMatch(tag::isInside)) {
      return Optional.empty();
    }
    for (int index = tag.end(); index < text.length(); index++) {
      final char current = text.charAt(index);
      if (current == LINE_END) {
        return Optional.of(index);
      }
      if (GALLERY_FORBIDDEN_CHARACTERS.indexOf(current) >= 0) {
        return Optional.empty();
      }
    }
    return Optional.empty();
  }

  private int restrict(final TagElement tag, final int possibleEnd) {
    int end = possibleEnd;
    while (end > tag.end()) {
      if (TRAILING_CHARACTERS.indexOf(text.charAt(end - 1)) >= 0) {
        end--;
      } else {
        final Optional<Integer> previousEnd = findPreviousEnd(end);
        if (previousEnd.isEmpty()) {
          return end;
        }
        end = previousEnd.get();
      }
    }
    return end;
  }

  private Optional<Integer> findPreviousEnd(final int end) {
    return Optional.ofNullable(breakBegins.get(end)).or(() -> findMovableReferenceBegin(end));
  }

  private Optional<Integer> findMovableReferenceBegin(final int end) {
    return Optional.ofNullable(referenceBegins.get(end))
        .filter(
            referenceBegin ->
                referenceBegin > 0
                    && PUNCTUATION_BEFORE_REFERENCE.indexOf(text.charAt(referenceBegin - 1)) < 0);
  }

  private static boolean isReference(final TagElement tag) {
    return tag.type().filter(WikiTagType.REF::equals).isPresent();
  }

  private static boolean isBetween(final TagElement tag, final int begin, final int end) {
    return tag.begin() >= begin && tag.begin() < end;
  }
}
