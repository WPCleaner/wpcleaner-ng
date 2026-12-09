package org.wpcleaner.lib.check.algorithm.toc;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

public final class TablesOfContents {

  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String TOC_MAGIC_WORD = "toc";

  private TablesOfContents() {}

  public static List<Element> find(
      final PageAnalysis analysis, final CheckAlgorithmConfiguration configuration) {
    return Stream.concat(
            analysis.getBehaviorSwitches().stream()
                .filter(behaviorSwitch -> TOC_MAGIC_WORD.equals(behaviorSwitch.magicWord())),
            findTocTemplates(analysis, configuration))
        .sorted(Comparator.comparingInt(Element::begin))
        .toList();
  }

  private static Stream<Element> findTocTemplates(
      final PageAnalysis analysis, final CheckAlgorithmConfiguration configuration) {
    final Set<PageTitle> tocTemplates =
        configuration.getStrings(PARAMETER_TEMPLATES).stream()
            .flatMap(name -> analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id).stream())
            .collect(Collectors.toSet());
    return analysis.getTemplates().stream()
        .filter(template -> tocTemplates.contains(template.title()))
        .map(Element.class::cast);
  }
}
