package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierLinkFinder;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplate;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnElement;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnScanner;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm069 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 69;

  private final IsbnScanner isbnScanner;
  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final SuggestedIdentifierTemplates suggestedIdentifierTemplates;

  public CheckAlgorithm069(
      final IsbnScanner isbnScanner,
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final SuggestedIdentifierTemplates suggestedIdentifierTemplates) {
    this.isbnScanner = isbnScanner;
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.suggestedIdentifierTemplates = suggestedIdentifierTemplates;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final WPCleanerConfiguration wpcleanerConfiguration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER);
    final List<SuggestedIdentifierTemplate> suggestedTemplates =
        suggestedIdentifierTemplates.of(analysis.getWiki(), WPCleanerParameter.ISBN_TEMPLATES);
    final IsbnCorrections corrections = new IsbnCorrections(analysis.getText(), suggestedTemplates);
    final IncorrectIsbnFinder incorrectFinder =
        new IncorrectIsbnFinder(analysis, wpcleanerConfiguration, corrections);
    final IsbnLinkFinder linkFinder = new IsbnLinkFinder(analysis, corrections);
    final IdentifierLinkFinder identifierLinkFinder = new IdentifierLinkFinder(analysis);
    final LinkedPrefixFinder prefixFinder =
        new LinkedPrefixFinder(analysis, UseTemplate.of(configuration));
    final List<CheckError> errors = new ArrayList<>();
    final Set<Integer> prefixedLinkBegins = new HashSet<>();
    for (final InternalLinkElement link : analysis.getInternalLinks()) {
      prefixFinder
          .find(link, ALGORITHM_NUMBER)
          .ifPresent(
              error -> {
                errors.add(error);
                prefixedLinkBegins.add(link.begin());
              });
    }
    for (final IsbnElement isbn : isbnScanner.scan(analysis)) {
      if (!prefixedLinkBegins.contains(isbn.begin())) {
        incorrectFinder
            .find(isbn, ALGORITHM_NUMBER)
            .or(() -> linkFinder.findSpecialPageLink(isbn, ALGORITHM_NUMBER))
            .or(
                () ->
                    identifierLinkFinder.findExternalLink(
                        isbn, corrections.of(isbn), ALGORITHM_NUMBER))
            .ifPresent(errors::add);
      }
    }
    for (final InternalLinkElement link : analysis.getInternalLinks()) {
      BookSources.findInternalLink(link, ALGORITHM_NUMBER).ifPresent(errors::add);
    }
    errors.addAll(new NowikiIsbnFinder(analysis, suggestedTemplates).find(ALGORITHM_NUMBER));
    for (final InterwikiLinkElement link : analysis.getInterwikiLinks()) {
      BookSources.findInterwikiLink(link, ALGORITHM_NUMBER).ifPresent(errors::add);
    }
    return distinctAreas(errors);
  }

  private static List<CheckError> distinctAreas(final List<CheckError> errors) {
    final List<CheckError> distinctErrors = new ArrayList<>();
    for (final CheckError error :
        errors.stream()
            .sorted(
                Comparator.comparingInt(CheckError::begin)
                    .thenComparing(Comparator.comparingInt(CheckError::end).reversed()))
            .toList()) {
      if (distinctErrors.stream()
          .noneMatch(
              existing -> existing.begin() <= error.begin() && error.end() <= existing.end())) {
        distinctErrors.add(error);
      }
    }
    return List.copyOf(distinctErrors);
  }
}
