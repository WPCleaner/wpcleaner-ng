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
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;

record ReferencesLists(List<Element> lists) {

  ReferencesLists {
    lists = List.copyOf(lists);
  }

  static ReferencesLists of(
      final PageAnalysis analysis, final WPCleanerConfiguration wpcleanerConfiguration) {
    final String references = WikiTagType.REFERENCES.getNormalizedName();
    final List<String> referencesTemplateNames =
        wpcleanerConfiguration.getLines(WPCleanerParameter.REFERENCES_TEMPLATES).stream()
            .map(line -> ConfigurationParser.splitLine(line).getFirst())
            .toList();
    return new ReferencesLists(
        Stream.<Element>concat(
                analysis.getCompleteTags().stream()
                    .filter(tag -> references.equals(tag.startTag().normalizedName())),
                ReferencesTemplates.of(analysis, referencesTemplateNames)
                    .findTemplates(analysis)
                    .stream())
            .toList());
  }

  boolean contains(final Element reference) {
    return lists.stream().anyMatch(reference::isInside);
  }
}
