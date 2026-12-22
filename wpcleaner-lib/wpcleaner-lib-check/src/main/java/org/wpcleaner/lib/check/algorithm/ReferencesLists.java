package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.WikiTagType;

record ReferencesLists(List<Element> lists) {

  ReferencesLists {
    lists = List.copyOf(lists);
  }

  static ReferencesLists of(
      final PageAnalysis analysis, final ReferencesTemplates referencesListTemplates) {
    return new ReferencesLists(
        Stream.<Element>concat(
                analysis.getCompleteTags(WikiTagType.REFERENCES).stream(),
                referencesListTemplates.findTemplates(analysis).stream())
            .toList());
  }

  boolean contains(final Element reference) {
    return lists.stream().anyMatch(reference::isInside);
  }
}
