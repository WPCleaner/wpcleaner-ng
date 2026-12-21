package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.table.TableCell;

final class AreaOverlap {

  private final List<Element> elements;

  private AreaOverlap(final List<Element> elements) {
    this.elements = elements;
  }

  static AreaOverlap of(final PageAnalysis analysis) {
    final List<Element> elements = new ArrayList<>();
    elements.addAll(analysis.getTemplates());
    elements.addAll(analysis.getParameters());
    elements.addAll(analysis.getFunctions());
    elements.addAll(analysis.getInternalLinks());
    elements.addAll(analysis.getExternalLinks());
    elements.addAll(analysis.getImages());
    elements.addAll(analysis.getCompleteTags());
    analysis
        .getTables()
        .forEach(
            table -> {
              elements.add(table);
              table.rows().stream()
                  .flatMap(row -> row.cells().stream())
                  .map(AreaOverlap::asElement)
                  .forEach(elements::add);
            });
    return new AreaOverlap(elements);
  }

  boolean crosses(final int begin, final int end) {
    return elements.stream().anyMatch(element -> crosses(element, begin, end));
  }

  private static boolean crosses(final Element element, final int begin, final int end) {
    final boolean beginInside = element.begin() < begin && begin < element.end();
    if (beginInside) {
      return end > element.end();
    }
    return element.begin() < end && end < element.end();
  }

  private static Element asElement(final TableCell cell) {
    return new CellElement(cell.begin(), cell.end());
  }

  private record CellElement(int begin, int end) implements Element {}
}
