package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a091;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.timeline.TimelineLinkElement;
import org.wpcleaner.api.analysis.timeline.TimelineLinkType;
import org.wpcleaner.api.repository.configuration.ConfigurationCache;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.repository.linktrail.LinkTrail;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.link.ArticleLink;
import org.wpcleaner.lib.check.algorithm.link.ArticleUrl;
import org.wpcleaner.lib.check.algorithm.link.BracketedArticleLink;
import org.wpcleaner.lib.check.algorithm.link.LanguageLinkTemplate;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateDefinition;

@Component
@SuppressWarnings({"PMD.CouplingBetweenObjects", "PMD.ExcessiveImports"})
public class CheckAlgorithm091 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 91;
  private static final String PARAMETER_LINK_TEMPLATES = "link_templates";
  private static final String PARAMETER_ONLY_LANGUAGE = "only_language";
  private static final String PARAMETER_ONLY_LOCAL = "only_local";
  private static final String IMAGE_LINK = "img_link";
  private static final char PIPE = '|';
  private static final char NAMESPACE_SEPARATOR = ':';
  private static final char FRAGMENT = '#';
  private static final String INVALID_TITLE_CHARACTERS = "{}|";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final ConfigurationCache<InterwikiIndex> interwikiIndex = new ConfigurationCache<>();

  public CheckAlgorithm091(final CheckWikiConfigurationRepository checkWikiRepository) {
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
    final CheckWikiConfiguration checkWikiConfiguration =
        checkWikiRepository.getConfiguration(analysis.getWiki());
    final CheckAlgorithmConfiguration configuration =
        checkWikiConfiguration
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final boolean onlyLanguage = configuration.getBoolean(PARAMETER_ONLY_LANGUAGE, true);
    final boolean onlyLocal = configuration.getBoolean(PARAMETER_ONLY_LOCAL, true);
    final InterwikiIndex interwikis =
        interwikiIndex.get(
            List.of(analysis.getInterwikis(), checkWikiConfiguration),
            () ->
                InterwikiIndex.of(
                    analysis.getInterwikis(), analysis.getWiki(), onlyLanguage, onlyLocal));
    final List<TemplateDefinition> linkTemplates =
        configuration.getTemplateDefinitions(
            PARAMETER_LINK_TEMPLATES, List.of(ArticleLink.URL_FIELD, ArticleLink.TEXT_FIELD));
    final List<LanguageLinkTemplate> languageLinkTemplates =
        LanguageLinkTemplate.of(checkWikiConfiguration);
    final LinkTemplates templates = new LinkTemplates(linkTemplates, languageLinkTemplates);
    final List<CheckError> errors = new ArrayList<>();
    analysis
        .getImages()
        .forEach(
            image ->
                analyzeImage(analysis, interwikis, image.title(), image.findParameter(IMAGE_LINK))
                    .ifPresent(errors::add));
    analysis.getGalleries().stream()
        .flatMap(gallery -> gallery.images().stream())
        .forEach(
            image ->
                analyzeImage(analysis, interwikis, image.title(), image.findParameter(IMAGE_LINK))
                    .ifPresent(errors::add));
    analysis
        .getExternalLinks()
        .forEach(
            link ->
                findInterwikiUrl(interwikis, link.target())
                    .map(found -> createError(analysis, link, found, templates))
                    .or(() -> analyzePipe(analysis, interwikis, link, templates))
                    .or(() -> analyzeInvalidTitle(analysis, interwikis, link, templates))
                    .ifPresent(errors::add));
    analysis
        .getTimelineLinks()
        .forEach(
            link ->
                findInterwikiUrl(interwikis, link.target())
                    .map(found -> createTimelineError(link, found))
                    .ifPresent(errors::add));
    return errors.stream().sorted(Comparator.comparingInt(CheckError::begin)).toList();
  }

  private static Optional<InterwikiUrl> findInterwikiUrl(
      final InterwikiIndex interwikis, final String url) {
    return ArticleUrl.parse(url)
        .flatMap(
            uri ->
                interwikis.findInterwikis(uri).stream()
                    .flatMap(
                        interwiki ->
                            ArticleUrl.of(interwiki, uri)
                                .map(articleUrl -> new InterwikiUrl(interwiki, articleUrl))
                                .stream())
                    .findFirst());
  }

  private static Optional<CheckError> analyzeImage(
      final PageAnalysis analysis,
      final InterwikiIndex interwikis,
      @Nullable final PageTitle image,
      final Optional<ImageParameter> link) {
    return link.flatMap(
        parameter ->
            Optional.ofNullable(parameter.argument())
                .flatMap(
                    argument ->
                        findInterwikiUrl(interwikis, argument)
                            .map(
                                found ->
                                    createImageError(
                                        analysis, image, parameter, argument, found))));
  }

  private static CheckError createImageError(
      final PageAnalysis analysis,
      @Nullable final PageTitle image,
      final ImageParameter parameter,
      final String argument,
      final InterwikiUrl found) {
    return new CheckError(
        ALGORITHM_NUMBER,
        parameter.begin() - 1,
        parameter.end(),
        Stream.<Suggestion>concat(
                createImageReplacement(analysis, image, parameter, argument, found).stream(),
                Stream.of(
                    new ExternalView(GT._T("External Viewer"), ArticleUrl.toViewedUrl(argument))))
            .toList());
  }

  private static Optional<Replacement> createImageReplacement(
      final PageAnalysis analysis,
      @Nullable final PageTitle image,
      final ImageParameter parameter,
      final String argument,
      final InterwikiUrl found) {
    if (!found.url().attributes().isEmpty()) {
      return Optional.empty();
    }
    if (isSameImage(analysis, image, found.url())) {
      return Optional.of(new Replacement("", false));
    }
    final String fragment = found.url().fragment();
    final String target =
        NAMESPACE_SEPARATOR
            + found.interwiki().prefix()
            + NAMESPACE_SEPARATOR
            + found.url().title()
            + (fragment == null ? "" : FRAGMENT + fragment);
    return Optional.of(new Replacement(PIPE + parameter.value().replace(argument, target), false));
  }

  private static boolean isSameImage(
      final PageAnalysis analysis, @Nullable final PageTitle image, final ArticleUrl url) {
    final int separator = url.title().indexOf(NAMESPACE_SEPARATOR);
    return image != null
        && separator > 0
        && analysis
            .normalizeTitle(url.title().substring(separator + 1), CommonNamespaces.FILE.id)
            .filter(image::equals)
            .isPresent();
  }

  private static Optional<CheckError> analyzePipe(
      final PageAnalysis analysis,
      final InterwikiIndex interwikis,
      final ExternalLinkElement link,
      final LinkTemplates templates) {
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
                                templates,
                                articleLink.linkTrail())))
        .findFirst();
  }

  private static Optional<CheckError> analyzeInvalidTitle(
      final PageAnalysis analysis,
      final InterwikiIndex interwikis,
      final ExternalLinkElement link,
      final LinkTemplates templates) {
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
    return findInterwikiUrl(interwikis, url)
        .map(
            found ->
                createError(
                    new LinkLocation(link.begin(), link.begin() + titleEnd, null, false, url),
                    found,
                    templates,
                    analysis.getLinkTrail()));
  }

  private static CheckError createError(
      final PageAnalysis analysis,
      final ExternalLinkElement link,
      final InterwikiUrl found,
      final LinkTemplates templates) {
    final ArticleLink articleLink =
        ArticleLink.of(analysis, link, found.url(), templates.linkTemplates());
    final String text = articleLink.text();
    final boolean automatic =
        found.interwiki().language() == null
            && link.bracketed()
            && text != null
            && found.url().attributes().isEmpty();
    return createError(
        new LinkLocation(articleLink.begin(), articleLink.end(), text, automatic, link.target()),
        found,
        templates,
        articleLink.linkTrail());
  }

  private static CheckError createTimelineError(
      final TimelineLinkElement link, final InterwikiUrl found) {
    final Stream<Suggestion> replacements =
        link.type() == TimelineLinkType.LINK_ATTRIBUTE || !found.url().attributes().isEmpty()
            ? Stream.empty()
            : Stream.of(
                new Replacement(
                    createInternalLink(
                        found,
                        link.text() == null ? found.url().title() : link.text(),
                        LinkTrail.NONE),
                    false));
    return new CheckError(
        ALGORITHM_NUMBER,
        link.begin(),
        link.end(),
        Stream.concat(
                replacements,
                Stream.of(
                    new ExternalView(
                        GT._T("External Viewer"), ArticleUrl.toViewedUrl(link.target()))))
            .toList());
  }

  private static String createInternalLink(
      final InterwikiUrl found, final String displayedText, final LinkTrail linkTrail) {
    return InternalLinkBuilder.to(found.interwiki().prefix() + ":" + found.url().title())
        .withAnchor(found.url().fragment())
        .withColon(true)
        .withLinkTrail(linkTrail)
        .withText(displayedText)
        .build();
  }

  private static CheckError createError(
      final LinkLocation location,
      final InterwikiUrl found,
      final LinkTemplates templates,
      final LinkTrail linkTrail) {
    final String displayedText = location.text() == null ? found.url().title() : location.text();
    final String replacement = createInternalLink(found, displayedText, linkTrail);
    final List<LanguageLinkTemplate> languageLinkTemplates =
        found.interwiki().language() != null ? templates.languageLinkTemplates() : List.of();
    final List<Suggestion> suggestions =
        Stream.of(
                Stream.of(new Replacement(replacement, location.automatic())),
                LanguageLinkTemplate.toLanguageLinkCheck(
                    found.interwiki(), found.url().title(), displayedText)
                    .stream(),
                languageLinkTemplates.stream()
                    .map(
                        template ->
                            template.toTextInput(
                                found.interwiki(), found.url().title(), displayedText)),
                Stream.of(
                    new ExternalView(
                        GT._T("External Viewer"), ArticleUrl.toViewedUrl(location.target()))))
            .<Suggestion>flatMap(Function.identity())
            .toList();
    return new CheckError(ALGORITHM_NUMBER, location.begin(), location.end(), suggestions);
  }

  private record LinkLocation(
      int begin, int end, @Nullable String text, boolean automatic, String target) {}

  private record InterwikiUrl(Interwiki interwiki, ArticleUrl url) {}

  private record LinkTemplates(
      List<TemplateDefinition> linkTemplates, List<LanguageLinkTemplate> languageLinkTemplates) {}
}
