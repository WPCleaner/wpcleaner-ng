package org.wpcleaner.lib.check.algorithm.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagElement;

final class IsbnTextAreas {

  private static final char LINK_BEGIN = '[';

  private final PageAnalysis analysis;

  IsbnTextAreas(final PageAnalysis analysis) {
    this.analysis = analysis;
  }

  Optional<Integer> findSkippedEnd(final int index) {
    final char character = analysis.getText().charAt(index);
    if (character == TagElement.TOKEN_START) {
      return findSkippedTagEnd(index);
    }
    if (character == LINK_BEGIN) {
      return findBeginningAt(analysis.getInterwikiLinks(), index).map(Element::end);
    }
    return Optional.empty();
  }

  Optional<Integer> findSkippedNameEnd(final int index) {
    final Optional<Integer> templateNameEnd =
        findInnermost(analysis.getTemplates(), index)
            .flatMap(
                template ->
                    template.parameters().isEmpty()
                        ? Optional.of(template.end())
                        : findPipeEnd(template.parameters().getFirst().begin() - 1, index));
    if (templateNameEnd.isPresent()) {
      return templateNameEnd;
    }
    return findInnermost(analysis.getImages(), index)
        .flatMap(
            image ->
                image.parameters().isEmpty()
                    ? Optional.of(image.end())
                    : findPipeEnd(image.parameters().getFirst().begin() - 1, index));
  }

  private Optional<Integer> findSkippedTagEnd(final int index) {
    final Optional<Integer> commentEnd =
        findInnermost(analysis.getComments(), index).map(Element::end);
    if (commentEnd.isPresent()) {
      return commentEnd;
    }
    return findInnermost(analysis.getTags(), index)
        .map(
            tag ->
                analysis.getCompleteTags().stream()
                    .filter(complete -> complete.startTag().equals(tag) && hasNonWikiContent(tag))
                    .map(Element::end)
                    .findFirst()
                    .orElse(tag.end()));
  }

  private static boolean hasNonWikiContent(final TagElement tag) {
    return tag.type().filter(type -> !type.hasWikiContent()).isPresent();
  }

  private static Optional<Integer> findPipeEnd(final int pipeIndex, final int index) {
    return index < pipeIndex ? Optional.of(pipeIndex + 1) : Optional.empty();
  }

  static <T extends Element> Optional<T> findInnermost(final List<T> elements, final int index) {
    return elements.stream()
        .filter(element -> element.begin() <= index && index < element.end())
        .max(Comparator.comparingInt(Element::begin));
  }

  static <T extends Element> Optional<T> findBeginningAt(final List<T> elements, final int index) {
    return elements.stream().filter(element -> element.begin() == index).findFirst();
  }
}
