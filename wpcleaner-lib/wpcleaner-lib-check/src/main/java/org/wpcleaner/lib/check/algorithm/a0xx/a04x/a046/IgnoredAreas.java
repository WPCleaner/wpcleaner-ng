package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a046;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

record IgnoredAreas(TextExclusions exclusions, List<Element> elements) {

  IgnoredAreas {
    elements = List.copyOf(elements);
  }

  boolean contains(final int index) {
    return exclusions.contains(index)
        || elements.stream().anyMatch(element -> element.begin() <= index && index < element.end());
  }
}
