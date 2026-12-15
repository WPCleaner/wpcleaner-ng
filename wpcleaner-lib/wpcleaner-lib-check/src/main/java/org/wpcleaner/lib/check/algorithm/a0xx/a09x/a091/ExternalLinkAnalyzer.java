package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a091;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.repository.linktrail.LinkTrail;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.link.ArticleLink;
import org.wpcleaner.lib.check.algorithm.link.ArticleUrl;
import org.wpcleaner.lib.check.algorithm.link.BracketedArticleLink;
import org.wpcleaner.lib.check.algorithm.link.LanguageLinkTemplate;
import org.wpcleaner.lib.check.configuration.TemplateDefinition;

final class ExternalLinkAnalyzer {

  private static final char PIPE = '|';
  private static final String INVALID_TITLE_CHARACTERS = "{}|";

  private final PageAnalysis analysis;
  private final InterwikiIndex interwikis;
  private final List<TemplateDefinition> linkTemplates;
  private final List<LanguageLinkTemplate> languageLinkTemplates;

  ExternalLinkAnalyzer(
      final PageAnalysis analysis,
      final InterwikiIndex interwikis,
      final List<TemplateDefinition> linkTemplates,
      final List<LanguageLinkTemplate> languageLinkTemplates) {
    this.analysis = analysis;
    this.interwikis = interwikis;
    this.linkTemplates = linkTemplates;
    this.languageLinkTemplates = languageLinkTemplates;
  }

  Optional<CheckError> analyze(final ExternalLinkElement link) {
    return interwikis
        .findInterwikiUrl(link.target())
        .map(found -> createError(link, found))
        .or(() -> analyzePipe(link))
        .or(() -> analyzeInvalidTitle(link));
  }

  private Optional<CheckError> analyzePipe(final ExternalLinkElement link) {
    if (!link.bracketed() || link.target().indexOf(PIPE) < 0) {
      return Optional.empty();
    }
    return ArticleUrl.parse(link.target().substring(0, link.target().indexOf(PIPE))).stream()
        .flatMap(uri -> interwikis.findInterwikis(uri).stream())
        .flatMap(
            interwiki ->
                BracketedArticleLink.of(analysis, link, interwiki).stream()
                    .map(
                        articleLink ->
                            createError(
                                new LinkLocation(
                                    articleLink.begin(),
                                    articleLink.end(),
                                    articleLink.displayedText() == null
                                            || articleLink.displayedText().isEmpty()
                                        ? null
                                        : articleLink.displayedText(),
                                    false,
                                    articleLink.target()),
                                new InterwikiUrl(interwiki, articleLink.url()),
                                articleLink.linkTrail())))
        .findFirst();
  }

  private Optional<CheckError> analyzeInvalidTitle(final ExternalLinkElement link) {
    if (link.bracketed()) {
      return Optional.empty();
    }
    final String target = link.target();
    final int titleEnd =
        IntStream.range(0, target.length())
            .filter(index -> INVALID_TITLE_CHARACTERS.indexOf(target.charAt(index)) >= 0)
            .findFirst()
            .orElse(-1);
    if (titleEnd <= 0) {
      return Optional.empty();
    }
    final String url = target.substring(0, titleEnd);
    return interwikis
        .findInterwikiUrl(url)
        .map(
            found ->
                createError(
                    new LinkLocation(link.begin(), link.begin() + titleEnd, null, false, url),
                    found,
                    analysis.getLinkTrail()));
  }

  private CheckError createError(final ExternalLinkElement link, final InterwikiUrl found) {
    final ArticleLink articleLink = ArticleLink.of(analysis, link, found.url(), linkTemplates);
    final String text = articleLink.text();
    final boolean automatic =
        found.interwiki().language() == null
            && link.bracketed()
            && text != null
            && found.url().attributes().isEmpty();
    return createError(
        new LinkLocation(articleLink.begin(), articleLink.end(), text, automatic, link.target()),
        found,
        articleLink.linkTrail());
  }

  private CheckError createError(
      final LinkLocation location, final InterwikiUrl found, final LinkTrail linkTrail) {
    final String displayedText = location.text() == null ? found.url().title() : location.text();
    final String replacement = found.internalLink(displayedText, linkTrail);
    final List<LanguageLinkTemplate> suggestedLanguageLinkTemplates =
        found.interwiki().language() != null ? languageLinkTemplates : List.of();
    final List<Suggestion> suggestions =
        Stream.of(
                Stream.of(new Replacement(replacement, location.automatic())),
                LanguageLinkTemplate.toLanguageLinkCheck(
                    found.interwiki(), found.url().title(), displayedText)
                    .stream(),
                suggestedLanguageLinkTemplates.stream()
                    .map(
                        template ->
                            template.toTextInput(
                                found.interwiki(), found.url().title(), displayedText)),
                Stream.of(
                    new ExternalView(
                        GT._T("External Viewer"), ArticleUrl.toViewedUrl(location.target()))))
            .<Suggestion>flatMap(Function.identity())
            .toList();
    return new CheckError(
        CheckAlgorithm091.ALGORITHM_NUMBER, location.begin(), location.end(), suggestions);
  }

  private record LinkLocation(
      int begin, int end, @Nullable String text, boolean automatic, String target) {}
}
