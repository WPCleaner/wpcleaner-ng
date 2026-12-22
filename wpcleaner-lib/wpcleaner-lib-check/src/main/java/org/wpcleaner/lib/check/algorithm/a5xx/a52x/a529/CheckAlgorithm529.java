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
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.ConfiguredIdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierInterwiki;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierMagicLinks;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnValues;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm529 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 529;
  private static final String ISBN_PARAMETER = "isbn";

  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final SuggestedIdentifierTemplates suggestedTemplates;
  private final ConfiguredIdentifierTemplates configuredTemplates;

  public CheckAlgorithm529(
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final CheckWikiConfigurationRepository checkWikiRepository,
      final SuggestedIdentifierTemplates suggestedTemplates,
      final ConfiguredIdentifierTemplates configuredTemplates) {
    this.wpcleanerRepository = wpcleanerRepository;
    this.checkWikiRepository = checkWikiRepository;
    this.suggestedTemplates = suggestedTemplates;
    this.configuredTemplates = configuredTemplates;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final WikiDefinition wiki = analysis.getWiki();
    final List<MagicLinkElement> isbns =
        new IdentifierMagicLinks(
                MagicLinkType.ISBN,
                ISBN_PARAMETER,
                configuredTemplates.ignoredTemplates(
                    wiki, WPCleanerParameter.ISBN_IGNORE_TEMPLATES),
                configuredTemplates.templates(wiki, WPCleanerParameter.ISBN_TEMPLATES),
                configuredTemplates.magicLinksIgnoredParameters(wiki))
            .outsideParameterValues(analysis);
    if (isbns.isEmpty()) {
      return List.of();
    }
    final WPCleanerConfiguration configuration = wpcleanerRepository.getConfiguration(wiki);
    final IsbnReplacements replacements =
        new IsbnReplacements(
            suggestedTemplates.of(analysis.getWiki(), WPCleanerParameter.ISBN_TEMPLATES),
            IdentifierInterwiki.of(
                configuration, WPCleanerParameter.ISBN_INTERWIKIS, IsbnValues.PREFIX),
            AutomaticReplacement.read(
                checkWikiRepository.getAlgorithmConfiguration(
                    analysis.getWiki(), ALGORITHM_NUMBER)));
    final String text = analysis.getText();
    return isbns.stream()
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
