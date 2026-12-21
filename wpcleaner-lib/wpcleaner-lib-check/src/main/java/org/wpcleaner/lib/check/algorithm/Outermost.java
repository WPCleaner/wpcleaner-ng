package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.wpcleaner.api.analysis.Element;

public final class Outermost {

  private Outermost() {}

  public static <T extends Element> List<T> of(final List<? extends T> elements) {
    final List<T> outermost = new ArrayList<>();
    int lastEnd = 0;
    for (final T element : elements.stream().sorted(Element.COMPARATOR).toList()) {
      if (element.begin() >= lastEnd) {
        outermost.add(element);
        lastEnd = element.end();
      }
    }
    return List.copyOf(outermost);
  }
}
