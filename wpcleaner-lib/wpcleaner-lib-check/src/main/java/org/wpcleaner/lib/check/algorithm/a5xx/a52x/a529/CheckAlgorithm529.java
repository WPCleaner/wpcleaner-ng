package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a529;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.magiclink.MagicLinkElement;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.magiclink.MagicLinkType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierInterwiki;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierParameterValues;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplate;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnScanner;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnValues;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm529 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 529;
  private static final String ISBN_PARAMETER = "isbn";

  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm529(
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final CheckWikiConfigurationRepository checkWikiRepository) {
    this.wpcleanerRepository = wpcleanerRepository;
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<MagicLinkElement> isbns =
        analysis.getMagicLinks().stream()
            .filter(link -> link.type() == MagicLinkType.ISBN)
            .toList();
    if (isbns.isEmpty()) {
      return List.of();
    }
    final WPCleanerConfiguration configuration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final IdentifierParameterValues parameterValues =
        new IdentifierParameterValues(
            analysis,
            ISBN_PARAMETER,
            IgnoredIdentifierTemplate.of(
                analysis, configuration, WPCleanerParameter.ISBN_IGNORE_TEMPLATES),
            IsbnScanner.templateLines(configuration));
    final IsbnReplacements replacements =
        new IsbnReplacements(
            SuggestedIdentifierTemplate.of(configuration, WPCleanerParameter.ISBN_TEMPLATES),
            IdentifierInterwiki.of(
                configuration, WPCleanerParameter.ISBN_INTERWIKIS, IsbnValues.PREFIX),
            AutomaticReplacement.read(
                checkWikiRepository.getAlgorithmConfiguration(
                    analysis.getWiki(), ALGORITHM_NUMBER)));
    final String text = analysis.getText();
    return isbns.stream()
        .filter(isbn -> !parameterValues.contains(isbn.begin()))
        .map(
            isbn ->
                replacements
                    .findAutomatic(ALGORITHM_NUMBER, text, isbn)
                    .orElseGet(
                        () ->
                            replacements.suggest(ALGORITHM_NUMBER, SurroundedIsbn.of(text, isbn))))
        .toList();
  }
}
