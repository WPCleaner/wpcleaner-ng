package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.lib.check.algorithm.Innermost;
import org.wpcleaner.lib.check.algorithm.InnermostFinder;

public final class IdentifierTextAreas {

  private static final char LINK_BEGIN = '[';
  public static final String SKIPPED_AREA_FIRST_CHARACTERS =
      String.valueOf(TagElement.TOKEN_START) + LINK_BEGIN;

  private final PageAnalysis analysis;
  private final InnermostFinder<CommentElement> comments;
  private final InnermostFinder<TagElement> tags;
  private final InnermostFinder<InterwikiLinkElement> interwikiLinks;
  private final Map<TagElement, Integer> nonWikiContentEnds;

  public IdentifierTextAreas(final PageAnalysis analysis) {
    this.analysis = analysis;
    this.comments = new InnermostFinder<>(analysis.getComments());
    this.tags = new InnermostFinder<>(analysis.getTags());
    this.interwikiLinks = new InnermostFinder<>(analysis.getInterwikiLinks());
    this.nonWikiContentEnds =
        analysis.getCompleteTags().stream()
            .filter(complete -> hasNonWikiContent(complete.startTag()))
            .collect(
                Collectors.toMap(
                    CompleteTagElement::startTag, Element::end, (first, second) -> first));
  }

  public Optional<Integer> findSkippedEnd(final int index) {
    final char character = analysis.getText().charAt(index);
    if (character == TagElement.TOKEN_START) {
      return findSkippedTagEnd(index);
    }
    if (character == LINK_BEGIN) {
      return interwikiLinks.findBeginningAt(index).map(Element::end);
    }
    return Optional.empty();
  }

  public Optional<Integer> findSkippedNameEnd(final int index) {
    final Optional<Integer> templateNameEnd =
        Innermost.find(analysis.getTemplates(), index)
            .flatMap(
                template ->
                    template.parameters().isEmpty()
                        ? Optional.of(template.end())
                        : findPipeEnd(template.parameters().getFirst().begin() - 1, index));
    if (templateNameEnd.isPresent()) {
      return templateNameEnd;
    }
    return Innermost.find(analysis.getImages(), index)
        .flatMap(
            image ->
                image.parameters().isEmpty()
                    ? Optional.of(image.end())
                    : findPipeEnd(image.parameters().getFirst().begin() - 1, index));
  }

  private Optional<Integer> findSkippedTagEnd(final int index) {
    final Optional<Integer> commentEnd = comments.find(index).map(Element::end);
    if (commentEnd.isPresent()) {
      return commentEnd;
    }
    return tags.find(index).map(tag -> nonWikiContentEnds.getOrDefault(tag, tag.end()));
  }

  private static boolean hasNonWikiContent(final TagElement tag) {
    return tag.type().filter(type -> !type.hasWikiContent()).isPresent();
  }

  private static Optional<Integer> findPipeEnd(final int pipeIndex, final int index) {
    return index < pipeIndex ? Optional.of(pipeIndex + 1) : Optional.empty();
  }
}
