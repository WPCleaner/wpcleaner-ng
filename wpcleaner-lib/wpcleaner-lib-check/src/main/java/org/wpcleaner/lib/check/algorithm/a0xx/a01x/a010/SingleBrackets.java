package org.wpcleaner.lib.check.algorithm.a0xx.a01x.a010;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

final class SingleBrackets {

  static final char OPEN = '[';
  static final char CLOSE = ']';

  private final PageAnalysis analysis;
  private final TextExclusions exclusions;
  private @Nullable Map<Integer, Integer> cachedSkippedEnds;

  private SingleBrackets(final PageAnalysis analysis, final TextExclusions exclusions) {
    this.analysis = analysis;
    this.exclusions = exclusions;
  }

  static SingleBrackets of(final PageAnalysis analysis, final TextExclusions exclusions) {
    return new SingleBrackets(analysis, exclusions);
  }

  static int skipForward(final String text, final int from, final char character) {
    int index = from;
    while (index < text.length() && text.charAt(index) == character) {
      index++;
    }
    return index;
  }

  static int skipBackward(final String text, final int from, final char character) {
    int index = from;
    while (index > 0 && text.charAt(index - 1) == character) {
      index--;
    }
    return index;
  }

  String removeUnpaired(final int begin, final int end) {
    final String text = analysis.getText();
    if (!containsBracket(text, begin, end)) {
      return text.substring(begin, end);
    }
    final Set<Integer> unpaired = findUnpaired(text, begin, end);
    if (unpaired.isEmpty()) {
      return text.substring(begin, end);
    }
    final StringBuilder cleanText = new StringBuilder(end - begin);
    for (int position = begin; position < end; position++) {
      if (!unpaired.contains(position)) {
        cleanText.append(text.charAt(position));
      }
    }
    return cleanText.toString();
  }

  private static boolean containsBracket(final String text, final int begin, final int end) {
    return text.indexOf(OPEN, begin, end) >= 0 || text.indexOf(CLOSE, begin, end) >= 0;
  }

  private Set<Integer> findUnpaired(final String text, final int begin, final int end) {
    final Map<Integer, Integer> skippedEnds = skippedEnds();
    final Deque<Integer> opened = new ArrayDeque<>();
    final Set<Integer> unpaired = new HashSet<>();
    int index = begin;
    while (index < end) {
      final int tokenEnd = skippedEnds.getOrDefault(index, index + 1);
      if (tokenEnd == index + 1 && isBracket(text, index) && !exclusions.contains(index)) {
        if (text.charAt(index) == OPEN) {
          opened.push(index);
        } else if (opened.isEmpty()) {
          unpaired.add(index);
        } else {
          opened.pop();
        }
      }
      index = tokenEnd;
    }
    unpaired.addAll(opened);
    return unpaired;
  }

  private Map<Integer, Integer> skippedEnds() {
    Map<Integer, Integer> skippedEnds = cachedSkippedEnds;
    if (skippedEnds == null) {
      skippedEnds =
          Stream.<List<? extends Element>>of(
                  analysis.getTemplates(),
                  analysis.getFunctions(),
                  analysis.getParameters(),
                  analysis.getTags())
              .<Element>flatMap(List::stream)
              .collect(Collectors.toUnmodifiableMap(Element::begin, Element::end, Math::max));
      cachedSkippedEnds = skippedEnds;
    }
    return skippedEnds;
  }

  private static boolean isBracket(final String text, final int index) {
    return text.charAt(index) == OPEN || text.charAt(index) == CLOSE;
  }
}
