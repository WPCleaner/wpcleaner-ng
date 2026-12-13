package org.wpcleaner.lib.check.algorithm.identifier.issn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextMatch;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextScanner;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextSyntax;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextSyntax.IncorrectPrefixEnd;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierValues;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

@Component
public class IssnScanner {

  private static final List<String> DEFAULT_ISSN_TEMPLATES = List.of("ISSN|1");
  private static final IdentifierTextSyntax TEXT_SYNTAX =
      new IdentifierTextSyntax(
          IssnElement.PREFIX,
          "issn",
          IncorrectPrefixEnd.NOT_DIGIT,
          ":;‐\t—=–#",
          IssnTextNumber::scan);

  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final PageAnalysisCacheKey<List<IssnElement>> cachedIssns =
      new PageAnalysisCacheKey<>(this::findIssns);

  IssnScanner(final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.wpcleanerRepository = wpcleanerRepository;
  }

  public List<IssnElement> scan(final PageAnalysis analysis) {
    return analysis.getCached(cachedIssns);
  }

  private List<IssnElement> findIssns(final PageAnalysis analysis) {
    final WPCleanerConfiguration configuration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final IssnTemplateScanner templateScanner =
        new IssnTemplateScanner(
            analysis,
            IgnoredIdentifierTemplate.of(
                analysis, configuration, WPCleanerParameter.ISSN_IGNORE_TEMPLATES),
            IssnFormattingTemplate.of(
                analysis, configuration.getLines(WPCleanerParameter.ISSN_AUTO_DASH_TEMPLATES)),
            IssnFormattingTemplate.of(
                analysis, configuration.getLines(WPCleanerParameter.ISSN_AUTO_FORMAT_TEMPLATES)));
    final List<IssnElement> templateIssns = new ArrayList<>();
    templateIssns.addAll(
        IdentifierTemplates.scanTemplates(
            analysis,
            configuration.getString(WPCleanerParameter.ISSN_TEMPLATES).isPresent()
                ? configuration.getLines(WPCleanerParameter.ISSN_TEMPLATES)
                : DEFAULT_ISSN_TEMPLATES,
            templateScanner::scanIssnTemplate));
    templateIssns.addAll(
        IdentifierTemplates.scanHelpNeededTemplates(
            analysis,
            configuration.getLines(WPCleanerParameter.ISSN_HELP_NEEDED_TEMPLATES),
            templateScanner::scanHelpNeededTemplate));
    final List<IssnElement> issns =
        IdentifierTemplates.scanParameters(
            analysis, templateIssns, templateScanner::scanIssnParameters);
    return new IdentifierTextScanner<>(
            analysis,
            TEXT_SYNTAX,
            IgnoredIdentifierTemplate.ofIncorrect(
                analysis, configuration, WPCleanerParameter.ISSN_IGNORE_INCORRECT_TEMPLATES),
            issns,
            match -> toIssn(analysis, match))
        .scan().stream().sorted(Comparator.comparingInt(Element::begin)).toList();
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
