package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a540;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;

record Content(
    String text,
    Map<Integer, Integer> ignoredByBegin,
    Map<Integer, Integer> ignoredByEnd,
    Map<Integer, Element> templatesByBegin) {

  private static final String BREAK_TAG = "br";

  static Content of(final PageAnalysis analysis) {
    final List<Element> ignored =
        Stream.of(
                analysis.getComments().stream(),
                analysis.getCategories().stream(),
                analysis.getBehaviorSwitches().stream(),
                analysis.getImages().stream(),
                analysis.getCompleteTags(WikiTagType.REF).stream(),
                analysis.getTags().stream().filter(Content::isIgnoredTag))
            .<Element>flatMap(stream -> stream)
            .toList();
    return new Content(
        analysis.getText(),
        ignored.stream().collect(Collectors.toMap(Element::begin, Element::end, Math::max)),
        ignored.stream().collect(Collectors.toMap(Element::end, Element::begin, Math::min)),
        analysis.getTemplates().stream()
            .collect(
                Collectors.toMap(Element::begin, Function.identity(), (first, second) -> first)));
  }

  int begin(final int from, final int to) {
    int index = from;
    Optional<Integer> next = findEndOfSkipped(index, to);
    while (next.isPresent()) {
      index = next.get();
      next = findEndOfSkipped(index, to);
    }
    return index;
  }

  int end(final int from, final int to) {
    int index = to;
    while (index > from) {
      final Integer ignoredBegin = ignoredByEnd.get(index);
      if (ignoredBegin != null && ignoredBegin >= from) {
        index = ignoredBegin;
      } else if (Character.isWhitespace(text.charAt(index - 1))) {
        index--;
      } else {
        return index;
      }
    }
    return index;
  }

  private Optional<Integer> findEndOfSkipped(final int index, final int to) {
    if (index >= to) {
      return Optional.empty();
    }
    if (Character.isWhitespace(text.charAt(index))) {
      return Optional.of(index + 1);
    }
    final Element template = templatesByBegin.get(index);
    if (template != null) {
      return Optional.of(template.end());
    }
    return Optional.ofNullable(ignoredByBegin.get(index)).filter(end -> end <= to);
  }

  private static boolean isIgnoredTag(final TagElement tag) {
    return BREAK_TAG.equals(tag.normalizedName())
        || (tag.kind() == TagKind.SELF_CLOSING && tag.is(WikiTagType.REF));
  }
}
