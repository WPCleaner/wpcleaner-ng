package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a547;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.function.Predicate;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.listitem.ListItemElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.IgnoredTemplates;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm547 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 547;
  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String BLANK_CHARACTERS = " \t\u00A0";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm547(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (!analysis.getPageTitle().isInMainNamespace()) {
      return List.of();
    }
    final List<ListItemElement> emptyItems =
        analysis.getListItems().stream().filter(CheckAlgorithm547::isEmpty).toList();
    if (emptyItems.isEmpty()) {
      return List.of();
    }
    final Predicate<ListItemElement> ignored =
        IgnoredTemplates.createIgnoredFilter(
            analysis,
            checkWikiRepository
                .getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER)
                .getTemplateParameters(PARAMETER_TEMPLATES));
    return emptyItems.stream()
        .filter(Predicate.not(ignored))
        .map(listItem -> EmptyListItemRemoval.of(analysis, listItem).toError(ALGORITHM_NUMBER))
        .toList();
  }

  private static boolean isEmpty(final ListItemElement listItem) {
    return listItem.definition() == null && isBlank(listItem.text());
  }

  private static boolean isBlank(final String text) {
    return text.chars().allMatch(character -> BLANK_CHARACTERS.indexOf(character) >= 0);
  }
}
