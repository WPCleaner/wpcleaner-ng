package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a102;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.lib.check.algorithm.identifier.ConfiguredIdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateScanner;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplates;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextMatch;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextScanner;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextSyntax;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextSyntax.IncorrectPrefixEnd;

final class PmidScanner {

  private static final String PMID_PARAMETER = "pmid";
  private static final IdentifierTextSyntax TEXT_SYNTAX =
      new IdentifierTextSyntax(
          PmidElement.PREFIX,
          "pmid",
          IncorrectPrefixEnd.ANY_CHARACTER,
          PmidElement.INCORRECT_CHARACTERS,
          PmidTextNumber::scan);

  private PmidScanner() {}

  static List<PmidElement> scan(
      final PageAnalysis analysis, final ConfiguredIdentifierTemplates configuredTemplates) {
    final PmidTemplateScanner valueScanner = new PmidTemplateScanner(analysis);
    final List<PmidElement> pmids =
        IdentifierTemplates.scan(
            analysis,
            new IdentifierTemplateScanner<>(
                PMID_PARAMETER,
                configuredTemplates.ignoredTemplates(
                    analysis.getWiki(), WPCleanerParameter.PMID_IGNORE_TEMPLATES),
                valueScanner::scanValue),
            configuredTemplates.templates(analysis.getWiki(), WPCleanerParameter.PMID_TEMPLATES),
            List.of());
    return new IdentifierTextScanner<>(
            analysis, TEXT_SYNTAX, List.of(), pmids, match -> toPmid(analysis, match))
        .scan().stream().sorted(Comparator.comparingInt(Element::begin)).toList();
  }

  private static PmidElement toPmid(final PageAnalysis analysis, final IdentifierTextMatch match) {
    return new PmidElement(
        match.begin(),
        match.end(),
        analysis.getText().substring(match.numberBegin(), match.numberEnd()),
        match.valid(),
        match.correct(),
        null);
  }
}
