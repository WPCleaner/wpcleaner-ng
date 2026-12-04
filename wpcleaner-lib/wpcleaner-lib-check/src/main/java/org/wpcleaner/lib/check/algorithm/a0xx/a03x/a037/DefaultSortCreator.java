package org.wpcleaner.lib.check.algorithm.a0xx.a03x.a037;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.utils.StringUtils;
import org.wpcleaner.lib.check.algorithm.sortkey.SortKeyBuilder;
import org.wpcleaner.lib.check.algorithm.sortkey.SortKeyReplacements;

@Component
class DefaultSortCreator {

  private static final String DEFAULT_SORT = "defaultsort";
  private static final String DEFAULT_ALIAS = "DEFAULTSORT";
  private static final String FUNCTION_SEPARATOR = ":";

  private final WPCleanerConfigurationRepository wpcleanerRepository;

  DefaultSortCreator(final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.wpcleanerRepository = wpcleanerRepository;
  }

  String create(
      final PageAnalysis analysis,
      final SortKeyReplacements replacements,
      final boolean specialCharactersReplaced) {
    return "{{"
        + findAlias(analysis)
        + FUNCTION_SEPARATOR
        + createSortKey(analysis, replacements, specialCharactersReplaced)
        + "}}";
  }

  private String findAlias(final PageAnalysis analysis) {
    return wpcleanerRepository
        .getConfiguration(analysis.getWiki())
        .getString(WPCleanerParameter.DEFAULTSORT)
        .map(String::trim)
        .map(
            alias ->
                alias.endsWith(FUNCTION_SEPARATOR)
                    ? alias.substring(0, alias.length() - FUNCTION_SEPARATOR.length())
                    : alias)
        .filter(
            alias ->
                analysis
                    .getMagicWord(DEFAULT_SORT)
                    .filter(magicWord -> magicWord.isPossibleAlias(alias))
                    .isPresent())
        .orElse(DEFAULT_ALIAS);
  }

  private static String createSortKey(
      final PageAnalysis analysis,
      final SortKeyReplacements replacements,
      final boolean specialCharactersReplaced) {
    final SortKeyBuilder sortKey = new SortKeyBuilder();
    analysis
        .getPageTitle()
        .text()
        .chars()
        .mapToObj(character -> (char) character)
        .forEach(
            character ->
                replacements
                    .findReplacement(character)
                    .filter(_ -> specialCharactersReplaced && !replacements.isAuthorized(character))
                    .ifPresentOrElse(
                        sortKey::append, () -> sortKey.append(String.valueOf(character))));
    return StringUtils.firstLetterTitleCase(sortKey.toString());
  }
}
