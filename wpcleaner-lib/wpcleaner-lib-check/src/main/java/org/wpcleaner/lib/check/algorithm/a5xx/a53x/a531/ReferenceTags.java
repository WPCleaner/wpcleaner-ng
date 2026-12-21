package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a531;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;

final class ReferenceTags {

  private ReferenceTags() {}

  static List<ClosedTagElement> findClosed(final PageAnalysis analysis) {
    final List<ClosedTagElement> closedTags = new ArrayList<>();
    final Deque<TagElement> openTags = new ArrayDeque<>();
    final List<CompleteTagElement> rawContentAreas = findRawContentAreas(analysis.getTags());
    analysis.getTags().stream()
        .filter(tag -> tag.is(WikiTagType.REF) && !tag.isInsideOne(rawContentAreas))
        .forEach(tag -> addReferenceTag(tag, openTags, closedTags));
    closedTags.sort(Element.COMPARATOR);
    return closedTags;
  }

  private static List<CompleteTagElement> findRawContentAreas(final List<TagElement> tags) {
    return tags.stream()
        .filter(ReferenceTags::startsRawContent)
        .flatMap(
            startTag ->
                findEndAfter(tags, startTag)
                    .map(endTag -> new CompleteTagElement(startTag, endTag))
                    .stream())
        .toList();
  }

  private static Optional<TagElement> findEndAfter(
      final List<TagElement> tags, final TagElement startTag) {
    return tags.stream()
        .filter(tag -> tag.begin() > startTag.begin() && isEndOf(tag, startTag.normalizedName()))
        .findFirst();
  }

  private static boolean isEndOf(final TagElement tag, final String tagName) {
    return tag.kind() == TagKind.END && tag.normalizedName().equals(tagName);
  }

  private static boolean startsRawContent(final TagElement tag) {
    return tag.kind() == TagKind.START
        && tag.type().map(type -> !type.hasWikiContent()).orElse(false);
  }

  private static void addReferenceTag(
      final TagElement tag, final Deque<TagElement> openTags, final List<ClosedTagElement> closed) {
    switch (tag.kind()) {
      case START -> openTags.push(tag);
      case SELF_CLOSING -> closed.add(ClosedTagElement.ofSelfClosing(tag));
      case END ->
          closeLastOpenTag(openTags, tag)
              .ifPresent(complete -> closed.add(ClosedTagElement.of(complete)));
    }
  }

  private static Optional<CompleteTagElement> closeLastOpenTag(
      final Deque<TagElement> openTags, final TagElement endTag) {
    if (openTags.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(new CompleteTagElement(openTags.pop(), endTag));
  }
}
