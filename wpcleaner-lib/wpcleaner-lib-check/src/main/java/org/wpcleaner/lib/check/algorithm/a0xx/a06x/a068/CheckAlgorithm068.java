package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a068;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.InteractiveGlobalFix;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.ArticleUrl;
import org.wpcleaner.lib.check.algorithm.LanguageLinkTemplate;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm068 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 68;
  private static final String TITLE_PARAMETER = "$1";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm068(final CheckWikiConfigurationRepository checkWikiRepository) {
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
    final List<LanguageLinkTemplate> templates =
        LanguageLinkTemplate.of(checkWikiRepository.getConfiguration(analysis.getWiki()));
    return analysis.getInterwikiLinks().stream()
        .flatMap(
            link ->
                findLanguageInterwiki(analysis, link.prefix()).stream()
                    .map(interwiki -> createError(link, interwiki, templates)))
        .toList();
  }

  @Override
  public List<InteractiveGlobalFix> interactiveGlobalFixes() {
    return List.of(new InteractiveGlobalFix(GT._T("Check all language links")));
  }

  private static Optional<Interwiki> findLanguageInterwiki(
      final PageAnalysis analysis, final String prefix) {
    final List<Interwiki> interwikis = analysis.getInterwikis();
    return Interwiki.findInterwiki(interwikis, prefix)
        .flatMap(
            interwiki ->
                interwiki.language() != null
                    ? Optional.of(interwiki)
                    : interwikis.stream()
                        .filter(other -> other.language() != null)
                        .filter(other -> other.url().equals(interwiki.url()))
                        .findFirst())
        .filter(interwiki -> !ArticleUrl.isWikiItself(analysis.getWiki(), interwiki));
  }

  private static CheckError createError(
      final InterwikiLinkElement link,
      final Interwiki interwiki,
      final List<LanguageLinkTemplate> templates) {
    final String text = link.text() != null ? link.text() : link.target();
    final String url =
        ArticleUrl.toViewedUrl(
            interwiki.url().replace(TITLE_PARAMETER, link.target().replace(' ', '_')));
    final List<Suggestion> suggestions =
        Stream.of(
                LanguageLinkTemplate.toLanguageLinkCheck(interwiki, link.target(), text).stream(),
                templates.stream()
                    .map(template -> template.toTextInput(interwiki, link.target(), text)),
                Stream.of(new ExternalView(GT._T("External Viewer"), url)))
            .<Suggestion>flatMap(Function.identity())
            .toList();
    return new CheckError(ALGORITHM_NUMBER, link.begin(), link.end(), suggestions);
  }
}
