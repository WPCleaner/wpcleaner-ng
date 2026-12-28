package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a549;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;

record SplitLink(List<InternalLinkElement> links, List<String> separators) {

  private static final char SPACE = ' ';
  private static final char NON_BREAKING_SPACE = '\u00A0';
  private static final char APOSTROPHE = '\'';

  SplitLink {
    links = List.copyOf(links);
    separators = List.copyOf(separators);
  }

  static List<SplitLink> findAll(final PageAnalysis analysis) {
    final List<InternalLinkElement> links = analysis.getInternalLinks();
    if (IntStream.range(1, links.size())
        .noneMatch(index -> haveSameDestination(links.get(index - 1), links.get(index)))) {
      return List.of();
    }
    final Map<Integer, TagElement> nowikiTags =
        analysis.getTags().stream()
            .filter(tag -> tag.is(WikiTagType.NOWIKI))
            .collect(Collectors.toMap(TagElement::begin, Function.identity()));
    final List<SplitLink> splitLinks = new ArrayList<>();
    int first = 0;
    while (first < links.size()) {
      final List<String> separators = new ArrayList<>();
      int last = first;
      while (last + 1 < links.size()
          && haveSameDestination(links.get(first), links.get(last + 1))) {
        final Optional<String> separator =
            separator(analysis.getText(), links.get(last), links.get(last + 1), nowikiTags);
        if (separator.isEmpty()) {
          break;
        }
        separators.add(separator.get());
        last++;
      }
      if (last > first) {
        splitLinks.add(new SplitLink(links.subList(first, last + 1), separators));
      }
      first = last + 1;
    }
    return splitLinks;
  }

  private static boolean haveSameDestination(
      final InternalLinkElement link, final InternalLinkElement otherLink) {
    final boolean sameTitle =
        link.title() == null
            ? link.target().equals(otherLink.target())
            : link.title().equals(otherLink.title());
    return sameTitle && Objects.equals(link.anchor(), otherLink.anchor());
  }

  private static Optional<String> separator(
      final String text,
      final InternalLinkElement link,
      final InternalLinkElement nextLink,
      final Map<Integer, TagElement> nowikiTags) {
    final StringBuilder separator = new StringBuilder();
    int index = link.end();
    while (index < nextLink.begin()) {
      final char character = text.charAt(index);
      final TagElement nowikiTag = nowikiTags.get(index);
      if (nowikiTag != null) {
        index = nowikiTag.end();
      } else if (character == SPACE || character == NON_BREAKING_SPACE || character == APOSTROPHE) {
        separator.append(character);
        index++;
      } else {
        return Optional.empty();
      }
    }
    return Optional.of(separator.toString());
  }

  InternalLinkElement first() {
    return links.getFirst();
  }

  InternalLinkElement last() {
    return links.getLast();
  }

  int begin() {
    return first().begin();
  }

  int end() {
    return last().end();
  }
}
