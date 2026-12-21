package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a526;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm526 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 526;
  private static final char TEMPLATE_START = '{';

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm526(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final YearLinkSettings settings =
        YearLinkSettings.read(
            checkWikiRepository.getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER));
    final boolean inMainNamespace = analysis.getPageTitle().isInMainNamespace();
    return analysis.getInternalLinks().stream()
        .flatMap(link -> YearLink.of(link, settings).stream())
        .map(yearLink -> createError(analysis, yearLink, settings, inMainNamespace))
        .toList();
  }

  private static CheckError createError(
      final PageAnalysis analysis,
      final YearLink yearLink,
      final YearLinkSettings settings,
      final boolean inMainNamespace) {
    final String text = analysis.getText();
    final InternalLinkElement link = yearLink.link();
    final int end = yearLink.isDisplayedAloneInText() ? endOfWord(text, link.end()) : link.end();
    final boolean botCanAskForHelp =
        inMainNamespace && end < text.length() && text.charAt(end) != TEMPLATE_START;
    final YearLinkSuggestions suggestions =
        new YearLinkSuggestions(
            yearLink, text.substring(link.end(), end), botCanAskForHelp, settings.helpRequests());
    return new CheckError(ALGORITHM_NUMBER, link.begin(), end, suggestions.build());
  }

  private static int endOfWord(final String text, final int begin) {
    int end = begin;
    while (end < text.length() && Character.isLetterOrDigit(text.charAt(end))) {
      end++;
    }
    return end;
  }
}
