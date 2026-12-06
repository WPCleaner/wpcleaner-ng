package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.Element;

public final class InnermostFinder<T extends Element> {

  private final List<T> elements;
  private final int[] maxEnds;

  public InnermostFinder(final List<T> elements) {
    this.elements = elements.stream().sorted(Comparator.comparingInt(Element::begin)).toList();
    this.maxEnds = new int[this.elements.size()];
    int maxEnd = Integer.MIN_VALUE;
    for (int position = 0; position < maxEnds.length; position++) {
      maxEnd = Math.max(maxEnd, this.elements.get(position).end());
      maxEnds[position] = maxEnd;
    }
  }

  public Optional<T> find(final int index) {
    int position = countBeginningUpTo(index) - 1;
    while (position >= 0 && maxEnds[position] > index) {
      if (elements.get(position).end() > index) {
        return Optional.of(findFirstWithSameBegin(position, index));
      }
      position--;
    }
    return Optional.empty();
  }

  public Optional<T> findBeginningAt(final int index) {
    final int position = countBeginningUpTo(index - 1);
    if (position < elements.size() && elements.get(position).begin() == index) {
      return Optional.of(elements.get(position));
    }
    return Optional.empty();
  }

  private T findFirstWithSameBegin(final int position, final int index) {
    final int begin = elements.get(position).begin();
    int first = position;
    for (int candidate = position - 1;
        candidate >= 0 && elements.get(candidate).begin() == begin;
        candidate--) {
      if (elements.get(candidate).end() > index) {
        first = candidate;
      }
    }
    return elements.get(first);
  }

  private int countBeginningUpTo(final int index) {
    int low = 0;
    int high = elements.size();
    while (low < high) {
      final int middle = (low + high) >>> 1;
      if (elements.get(middle).begin() <= index) {
        low = middle + 1;
      } else {
        high = middle;
      }
    }
    return low;
  }
}
