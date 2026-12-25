package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a067;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.lib.check.algorithm.ReferenceGrouper;

record PunctuationConfiguration(
    String separator,
    List<String> abbreviations,
    Map<PageTitle, Set<String>> safeTemplates,
    ReferenceGrouper grouper) {

  PunctuationConfiguration {
    abbreviations = List.copyOf(abbreviations);
    safeTemplates = Map.copyOf(safeTemplates);
  }
}
