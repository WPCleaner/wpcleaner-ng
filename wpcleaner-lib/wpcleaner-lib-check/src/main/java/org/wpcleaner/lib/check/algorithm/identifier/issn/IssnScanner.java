package org.wpcleaner.lib.check.algorithm.identifier.issn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.algorithm.identifier.ConfiguredIdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateScanner;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextMatch;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextScanner;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextSyntax;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextSyntax.IncorrectPrefixEnd;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierValues;

@Component
public class IssnScanner {

  private static final String ISSN_PARAMETER = "issn";
  private static final IdentifierTextSyntax TEXT_SYNTAX =
      new IdentifierTextSyntax(
          IssnElement.PREFIX,
          "issn",
          IncorrectPrefixEnd.NOT_DIGIT,
          ":;‐\t—=–#",
          IssnTextNumber::scan);

  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final ConfiguredIdentifierTemplates configuredTemplates;
  private final PageAnalysisCacheKey<List<IssnElement>> cachedIssns =
      new PageAnalysisCacheKey<>(this::findIssns);
  private final WikiCacheKey<List<IssnFormattingTemplate>> autoDashTemplates =
      new WikiCacheKey<>(
          wiki -> formattingTemplates(wiki, WPCleanerParameter.ISSN_AUTO_DASH_TEMPLATES));
  private final WikiCacheKey<List<IssnFormattingTemplate>> autoFormatTemplates =
      new WikiCacheKey<>(
          wiki -> formattingTemplates(wiki, WPCleanerParameter.ISSN_AUTO_FORMAT_TEMPLATES));

  IssnScanner(
      final WikiCacheRepository wikiCacheRepository,
      final NamespaceRepository namespaceRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final ConfiguredIdentifierTemplates configuredTemplates) {
    this.wikiCacheRepository = wikiCacheRepository;
    this.namespaceRepository = namespaceRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.configuredTemplates = configuredTemplates;
  }

  public List<IssnElement> scan(final PageAnalysis analysis) {
    return analysis.getCached(cachedIssns);
  }

  private List<IssnElement> findIssns(final PageAnalysis analysis) {
    final WikiDefinition wiki = analysis.getWiki();
    final IssnTemplateScanner valueScanner =
        new IssnTemplateScanner(
            analysis,
            wikiCacheRepository.getCached(wiki, autoDashTemplates),
            wikiCacheRepository.getCached(wiki, autoFormatTemplates));
    final List<IssnElement> issns =
        IdentifierTemplates.scan(
            analysis,
            new IdentifierTemplateScanner<>(
                ISSN_PARAMETER,
                configuredTemplates.ignoredTemplates(
                    wiki, WPCleanerParameter.ISSN_IGNORE_TEMPLATES),
                valueScanner::scanValue),
            configuredTemplates.templates(wiki, WPCleanerParameter.ISSN_TEMPLATES),
            configuredTemplates.helpNeededTemplates(
                wiki, WPCleanerParameter.ISSN_HELP_NEEDED_TEMPLATES));
    return new IdentifierTextScanner<>(
            analysis,
            TEXT_SYNTAX,
            configuredTemplates.ignoredIncorrectTemplates(
                wiki, WPCleanerParameter.ISSN_IGNORE_INCORRECT_TEMPLATES),
            issns,
            match -> toIssn(analysis, match))
        .scan().stream().sorted(Comparator.comparingInt(Element::begin)).toList();
  }

  private List<IssnFormattingTemplate> formattingTemplates(
      final WikiDefinition wiki, final WPCleanerParameter parameter) {
    return IssnFormattingTemplate.of(
        wpcleanerRepository.getConfiguration(wiki).getLines(parameter),
        namespaceRepository.getTitleNormalizer(wiki));
  }

  private static IssnElement toIssn(final PageAnalysis analysis, final IdentifierTextMatch match) {
    return new IssnElement(
        match.begin(),
        match.end(),
        analysis.getText().substring(match.numberBegin(), match.numberEnd()),
        IdentifierValues.cleanNumber(
            analysis, match.numberBegin(), match.numberEnd(), IssnElement.POSSIBLE_CHARACTERS),
        match.valid(),
        match.correct(),
        false,
        null);
  }
}
