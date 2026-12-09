package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a096;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm096 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 96;
  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String TOC_MAGIC_WORD = "toc";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm096(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<TitleElement> titles = analysis.getTitles();
    if (titles.isEmpty()) {
      return List.of();
    }
    final int firstTitleBegin = titles.getFirst().begin();
    return Stream.concat(
            analysis.getBehaviorSwitches().stream()
                .filter(behaviorSwitch -> TOC_MAGIC_WORD.equals(behaviorSwitch.magicWord())),
            findTocTemplates(analysis))
        .filter(toc -> toc.begin() > firstTitleBegin)
        .sorted(Comparator.comparingInt(Element::begin))
        .map(toc -> new CheckError(ALGORITHM_NUMBER, toc.begin(), toc.end(), List.of()))
        .toList();
  }

  private Stream<Element> findTocTemplates(final PageAnalysis analysis) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final Set<PageTitle> tocTemplates =
        configuration.getStrings(PARAMETER_TEMPLATES).stream()
            .flatMap(name -> analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id).stream())
            .collect(Collectors.toSet());
    return analysis.getTemplates().stream()
        .filter(template -> tocTemplates.contains(template.title()))
        .map(Element.class::cast);
  }
}
