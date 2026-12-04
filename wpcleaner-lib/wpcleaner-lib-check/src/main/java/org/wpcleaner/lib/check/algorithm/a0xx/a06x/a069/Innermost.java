package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.Element;

final class Innermost {

  private Innermost() {}

  static <T extends Element> Optional<T> find(final List<T> elements, final int index) {
    return elements.stream()
        .filter(element -> element.begin() <= index && index < element.end())
        .max(Comparator.comparingInt(Element::begin));
  }

  static <T extends Element> Optional<T> findBeginningAt(final List<T> elements, final int index) {
    return elements.stream().filter(element -> element.begin() == index).findFirst();
  }
}
