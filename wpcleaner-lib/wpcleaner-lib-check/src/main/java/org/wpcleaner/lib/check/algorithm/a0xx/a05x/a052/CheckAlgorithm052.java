package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a052;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.category.CategoryElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.IgnoredTemplates;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm052 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 52;
  private static final String PARAMETER_IGNORE_TEMPLATES = "ignore_templates";
  private static final String PARAMETER_IGNORE_PARAMETERS = "ignore_parameters";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm052(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(
        new GlobalFix(GT._T("Move all categories after the last title"), CategoriesMove::apply));
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getTitles().isEmpty()) {
      return List.of();
    }
    final int lastTitleBegin = analysis.getTitles().getLast().begin();
    final List<CategoryElement> categories =
        analysis.getCategories().stream()
            .filter(category -> category.begin() < lastTitleBegin)
            .toList();
    if (categories.isEmpty()) {
      return List.of();
    }
    final Predicate<CategoryElement> ignored = createIgnoredFilter(analysis);
    return categories.stream()
        .filter(category -> !ignored.test(category))
        .map(CheckAlgorithm052::createError)
        .toList();
  }

  private Predicate<CategoryElement> createIgnoredFilter(final PageAnalysis analysis) {
    return IgnoredTemplates.createIgnoredFilter(
        analysis,
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()))
            .getTemplateParameters(PARAMETER_IGNORE_TEMPLATES, PARAMETER_IGNORE_PARAMETERS));
  }

  private static CheckError createError(final CategoryElement category) {
    return new CheckError(
        ALGORITHM_NUMBER,
        category.begin(),
        category.end(),
        category.name().isEmpty() ? List.of(new Replacement("", true)) : List.of());
  }
}
