package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a068;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.InteractiveGlobalFix;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.link.ArticleUrl;
import org.wpcleaner.lib.check.algorithm.link.ConfiguredLanguageLinkTemplates;
import org.wpcleaner.lib.check.algorithm.link.LanguageLinkTemplate;

@Component
public class CheckAlgorithm068 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 68;
  private static final String TITLE_PARAMETER = "$1";
  private static final char PREFIX_SEPARATOR = ':';

  private final ConfiguredLanguageLinkTemplates configuredLanguageLinkTemplates;

  public CheckAlgorithm068(final ConfiguredLanguageLinkTemplates configuredLanguageLinkTemplates) {
    this.configuredLanguageLinkTemplates = configuredLanguageLinkTemplates;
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
        configuredLanguageLinkTemplates.of(analysis.getWiki());
    return analysis.getInterwikiLinks().stream()
        .flatMap(
            link ->
                findDistantLink(analysis, link.prefix(), link.target())
                    .filter(
                        distantLink ->
                            !ArticleUrl.isWikiItself(analysis.getWiki(), distantLink.interwiki()))
                    .stream()
                    .map(distantLink -> createError(link, distantLink, templates)))
        .toList();
  }

  @Override
  public List<InteractiveGlobalFix> interactiveGlobalFixes() {
    return List.of(new InteractiveGlobalFix(GT._T("Check all language links")));
  }

  private static Optional<DistantLink> findDistantLink(
      final PageAnalysis analysis, final String prefix, final String target) {
    final List<Interwiki> interwikis = analysis.getInterwikis();
    return Interwiki.findInterwiki(interwikis, prefix)
        .flatMap(
            interwiki -> {
              if (interwiki.language() != null) {
                return Optional.of(new DistantLink(interwiki, target));
              }
              final int separator = target.indexOf(PREFIX_SEPARATOR);
              if (separator > 0) {
                final String nestedPrefix =
                    PageTitleNormalizer.normalizeSpaces(target.substring(0, separator))
                        .toLowerCase(Locale.ROOT);
                if (Interwiki.findInterwiki(interwikis, nestedPrefix).isPresent()) {
                  return findDistantLink(
                      analysis, nestedPrefix, target.substring(separator + 1).trim());
                }
              }
              return interwikis.stream()
                  .filter(other -> other.language() != null)
                  .filter(other -> other.url().equals(interwiki.url()))
                  .findFirst()
                  .map(language -> new DistantLink(language, target));
            });
  }

  private static CheckError createError(
      final InterwikiLinkElement link,
      final DistantLink distantLink,
      final List<LanguageLinkTemplate> templates) {
    final Interwiki interwiki = distantLink.interwiki();
    final String target = distantLink.target();
    final String text = link.text() != null ? link.text() : target;
    final String url =
        ArticleUrl.toViewedUrl(interwiki.url().replace(TITLE_PARAMETER, target.replace(' ', '_')));
    final List<Suggestion> suggestions =
        Stream.of(
                LanguageLinkTemplate.toLanguageLinkCheck(interwiki, target, text).stream(),
                templates.stream().map(template -> template.toTextInput(interwiki, target, text)),
                Stream.of(new ExternalView(GT._T("External Viewer"), url)))
            .<Suggestion>flatMap(Function.identity())
            .toList();
    return new CheckError(ALGORITHM_NUMBER, link.begin(), link.end(), suggestions);
  }

  private record DistantLink(Interwiki interwiki, String target) {}
}
