package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a092;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm092 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 92;
  private static final String PARAMETER_MAX_LEVEL = "max_level";
  private static final String PARAMETER_ONLY_CONSECUTIVE = "only_consecutive";
  private static final String TITLE_END = ":";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm092(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() % 2 != 0) {
      return List.of();
    }
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final int maxLevel = getMaxLevel(configuration);
    final boolean onlyConsecutive = configuration.getBoolean(PARAMETER_ONLY_CONSECUTIVE);
    final List<TitleElement> titles = analysis.getTitles();
    final DuplicateSections sections = new DuplicateSections(analysis, titles);
    final Map<Integer, Map<String, TitleElement>> knownTitles = new HashMap<>();
    final Map<Integer, CheckError> errors = new TreeMap<>();
    for (int index = 0; index < titles.size(); index++) {
      final TitleElement title = titles.get(index);
      final int titleIndex = index;
      knownTitles.keySet().removeIf(level -> level > title.level());
      if (title.level() <= maxLevel) {
        findFirstTitle(
                knownTitles.computeIfAbsent(title.level(), _ -> new HashMap<>()),
                title,
                onlyConsecutive)
            .map(
                firstTitle ->
                    sections.createError(
                        titleIndex, firstTitle, isDuplicateOfPrevious(titles, titleIndex)))
            .ifPresent(error -> errors.putIfAbsent(error.begin(), error));
      }
    }
    return List.copyOf(errors.values());
  }

  private static Optional<TitleElement> findFirstTitle(
      final Map<String, TitleElement> sameLevelTitles,
      final TitleElement title,
      final boolean onlyConsecutive) {
    final String cleanedTitle = cleanTitle(title);
    final TitleElement firstTitle = sameLevelTitles.get(cleanedTitle);
    if (firstTitle != null) {
      return Optional.of(firstTitle);
    }
    if (onlyConsecutive) {
      sameLevelTitles.clear();
    }
    sameLevelTitles.put(cleanedTitle, title);
    return Optional.empty();
  }

  private static int getMaxLevel(final CheckAlgorithmConfiguration configuration) {
    return configuration
        .getString(PARAMETER_MAX_LEVEL)
        .map(String::trim)
        .filter(level -> !level.isEmpty() && level.chars().allMatch(Character::isDigit))
        .map(Integer::parseInt)
        .orElse(Integer.MAX_VALUE);
  }

  private static boolean isDuplicateOfPrevious(final List<TitleElement> titles, final int index) {
    if (index == 0) {
      return false;
    }
    final TitleElement previous = titles.get(index - 1);
    final TitleElement title = titles.get(index);
    return previous.level() == title.level() && cleanTitle(previous).equals(cleanTitle(title));
  }

  private static String cleanTitle(final TitleElement title) {
    final String text = title.title();
    return text.endsWith(TITLE_END)
        ? text.substring(0, text.length() - TITLE_END.length()).trim()
        : text;
  }
}
