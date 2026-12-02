package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.Element;

public record IgnoredAreas(TextExclusions exclusions, List<Element> elements) {

  public IgnoredAreas {
    elements = List.copyOf(elements);
  }

  public boolean contains(final int index) {
    return exclusions.contains(index)
        || elements.stream().anyMatch(element -> element.begin() <= index && index < element.end());
  }
}
