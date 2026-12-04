package org.wpcleaner.lib.check.algorithm.a0xx.a03x.a037;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.category.CategoryElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.sortkey.SortKeyReplacements;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm037 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 37;
  private static final int SPECIAL_CHARACTERS_ALGORITHM_NUMBER = 6;
  private static final String DEFAULT_SORT = "defaultsort";
  private static final String PARAMETER_FIRST_CHARACTERS = "first_characters";
  private static final String PARAMETER_TEMPLATES = "templates";
  private static final int DEFAULT_FIRST_CHARACTERS = 5;
  private static final char LINE_END = '\n';
  private static final char SPACE = ' ';
  private static final String REDIRECT_SEPARATOR = "\n\n";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final DefaultSortCreator defaultSortCreator;

  public CheckAlgorithm037(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final DefaultSortCreator defaultSortCreator) {
    this.checkWikiRepository = checkWikiRepository;
    this.defaultSortCreator = defaultSortCreator;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final CheckWikiConfiguration checkWikiConfiguration =
        checkWikiRepository.getConfiguration(analysis.getWiki());
    final CheckAlgorithmConfiguration configuration =
        checkWikiConfiguration
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final String title = analysis.getPageTitle().text();
    final String checkedTitle =
        title.substring(0, Math.min(title.length(), getFirstCharacters(configuration)));
    final SortKeyReplacements replacements =
        SortKeyReplacements.of(checkWikiConfiguration, analysis.getWiki());
    final SpecialCharacterScan scan = SpecialCharacterScan.of(checkedTitle, replacements);
    if (!scan.found() || hasDefaultSort(analysis) || !hasCategoryWithoutSortKey(analysis)) {
      return List.of();
    }
    final boolean specialCharactersReported =
        checkWikiConfiguration
            .getAlgorithm(SPECIAL_CHARACTERS_ALGORITHM_NUMBER)
            .filter(CheckAlgorithmConfiguration::isActive)
            .isPresent();
    return List.of(
        createError(
            analysis,
            configuration,
            replacements,
            analysis.getCategories().getFirst(),
            scan.replaceable() && specialCharactersReported,
            specialCharactersReported));
  }

  private static int getFirstCharacters(final CheckAlgorithmConfiguration configuration) {
    return configuration
        .getString(PARAMETER_FIRST_CHARACTERS)
        .map(String::trim)
        .filter(value -> !value.isEmpty() && value.chars().allMatch(Character::isDigit))
        .map(Integer::parseInt)
        .orElse(DEFAULT_FIRST_CHARACTERS);
  }

  private static boolean hasDefaultSort(final PageAnalysis analysis) {
    return analysis.getFunctions().stream()
        .anyMatch(function -> DEFAULT_SORT.equals(function.magicWord()));
  }

  private static boolean hasCategoryWithoutSortKey(final PageAnalysis analysis) {
    return analysis.getCategories().stream()
        .anyMatch(category -> category.sortKey() == null || category.sortKey().isEmpty());
  }

  private CheckError createError(
      final PageAnalysis analysis,
      final CheckAlgorithmConfiguration configuration,
      final SortKeyReplacements replacements,
      final CategoryElement category,
      final boolean replaceable,
      final boolean specialCharactersReplaced) {
    final String text = analysis.getText();
    final boolean lineBegin = isLineBegin(text, category.begin());
    final boolean redirectSeparated = !lineBegin && analysis.getRedirect().isPresent();
    final boolean automatic =
        replaceable
            && (lineBegin || redirectSeparated)
            && isLineEnd(text, category.end())
            && isAfterTitles(analysis, category)
            && !hasTemplate(analysis, configuration);
    final String replacement =
        (redirectSeparated ? REDIRECT_SEPARATOR : "")
            + defaultSortCreator.create(analysis, replacements, specialCharactersReplaced)
            + LINE_END
            + text.substring(category.begin(), category.end());
    return new CheckError(
        ALGORITHM_NUMBER,
        category.begin(),
        category.end(),
        List.of(new Replacement(replacement, GT._T("Add DEFAULTSORT"), automatic)));
  }

  private static boolean isLineBegin(final String text, final int begin) {
    int index = begin;
    while (index > 0 && text.charAt(index - 1) == SPACE) {
      index--;
    }
    return index == 0 || text.charAt(index - 1) == LINE_END;
  }

  private static boolean isLineEnd(final String text, final int end) {
    int index = end;
    while (index < text.length() && text.charAt(index) == SPACE) {
      index++;
    }
    return index == text.length() || text.charAt(index) == LINE_END;
  }

  private static boolean isAfterTitles(
      final PageAnalysis analysis, final CategoryElement category) {
    return analysis.getTitles().stream()
        .mapToInt(TitleElement::end)
        .allMatch(end -> end <= category.begin());
  }

  private static boolean hasTemplate(
      final PageAnalysis analysis, final CheckAlgorithmConfiguration configuration) {
    final Set<PageTitle> templates =
        configuration.getStrings(PARAMETER_TEMPLATES).stream()
            .flatMap(name -> analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id).stream())
            .collect(Collectors.toSet());
    return analysis.getTemplates().stream()
        .anyMatch(template -> templates.contains(template.title()));
  }
}
