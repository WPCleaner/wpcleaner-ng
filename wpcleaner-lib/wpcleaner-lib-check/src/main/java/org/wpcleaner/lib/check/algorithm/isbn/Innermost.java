package org.wpcleaner.lib.check.algorithm.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.Element;

public final class Innermost {

  private Innermost() {}

  public static <T extends Element> Optional<T> find(final List<T> elements, final int index) {
    return elements.stream()
        .filter(element -> element.begin() <= index && index < element.end())
        .max(Comparator.comparingInt(Element::begin));
  }

  public static <T extends Element> Optional<T> findBeginningAt(
      final List<T> elements, final int index) {
    return elements.stream().filter(element -> element.begin() == index).findFirst();
  }
}
