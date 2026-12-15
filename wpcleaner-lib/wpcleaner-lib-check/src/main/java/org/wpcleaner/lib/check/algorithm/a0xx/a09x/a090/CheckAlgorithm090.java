package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a090;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.api.analysis.timeline.TimelineLinkType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.specialpage.SpecialPageRepository;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.link.ArticleLink;
import org.wpcleaner.lib.check.algorithm.link.ArticleUrl;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateDefinition;

@Component
public class CheckAlgorithm090 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 90;
  private static final String PARAMETER_HISTORY_TEMPLATES = "history_templates";
  private static final String PARAMETER_LINK_TEMPLATES = "link_templates";
  private static final String PARAMETER_OLDID_TEMPLATES = "oldid_templates";
  private static final String PARAMETER_PREFIX_INDEX_TEMPLATES = "prefix_index_templates";
  private static final String IMAGE_LINK = "img_link";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final SpecialPageRepository specialPageRepository;

  public CheckAlgorithm090(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final SpecialPageRepository specialPageRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.specialPageRepository = specialPageRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final int namespace = analysis.getPageTitle().namespace();
    if (namespace % 2 != 0) {
      return List.of();
    }
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final ArticleLinkTemplates templates =
        new ArticleLinkTemplates(
            configuration.getTemplateDefinitions(
                PARAMETER_HISTORY_TEMPLATES, ArticleLinkTemplates.HISTORY_FIELDS),
            configuration.getTemplateDefinitions(
                PARAMETER_OLDID_TEMPLATES, ArticleLinkTemplates.OLDID_FIELDS),
            configuration.getTemplateDefinitions(
                PARAMETER_PREFIX_INDEX_TEMPLATES, ArticleLinkTemplates.PREFIX_INDEX_FIELDS));
    final List<TemplateDefinition> linkTemplates =
        configuration.getTemplateDefinitions(
            PARAMETER_LINK_TEMPLATES, List.of(ArticleLink.URL_FIELD, ArticleLink.TEXT_FIELD));
    final List<CompleteTagElement> codeTags = findTags(analysis, HtmlTagType.CODE);
    final List<CheckError> errors = new ArrayList<>();
    analysis
        .getImages()
        .forEach(
            image ->
                analyzeImage(analysis, image.title(), image.findParameter(IMAGE_LINK))
                    .ifPresent(errors::add));
    analysis.getGalleries().stream()
        .flatMap(gallery -> gallery.images().stream())
        .forEach(
            image ->
                analyzeImage(analysis, image.title(), image.findParameter(IMAGE_LINK))
                    .ifPresent(errors::add));
    analysis.getInternalLinks().stream()
        .filter(link -> isLinkToHost(analysis, link))
        .forEach(
            link ->
                errors.add(new CheckError(ALGORITHM_NUMBER, link.begin(), link.end(), List.of())));
    final ExternalLinkAnalyzer externalLinkAnalyzer =
        new ExternalLinkAnalyzer(analysis, templates, linkTemplates, specialPageRepository);
    analysis.getExternalLinks().stream()
        .filter(link -> !link.isInsideOne(codeTags))
        .forEach(link -> externalLinkAnalyzer.analyze(link).ifPresent(errors::add));
    analysis
        .getTimelineLinks()
        .forEach(
            link ->
                ArticleUrl.of(analysis.getWiki(), link.target())
                    .map(
                        url ->
                            new CheckError(
                                ALGORITHM_NUMBER,
                                link.begin(),
                                link.end(),
                                link.type() == TimelineLinkType.LINK_ATTRIBUTE
                                        || !url.attributes().isEmpty()
                                    ? List.of()
                                    : List.of(
                                        new Replacement(
                                            ArticleLink.of(analysis, link, url).timelineLink(),
                                            false))))
                    .ifPresent(errors::add));
    return errors.stream().sorted(Comparator.comparingInt(CheckError::begin)).toList();
  }

  private static List<CompleteTagElement> findTags(
      final PageAnalysis analysis, final TagType type) {
    return analysis.getCompleteTags(type);
  }

  private static Optional<CheckError> analyzeImage(
      final PageAnalysis analysis,
      @Nullable final PageTitle image,
      final Optional<ImageParameter> link) {
    return link.flatMap(
        parameter ->
            Optional.ofNullable(parameter.argument())
                .flatMap(argument -> ArticleUrl.of(analysis.getWiki(), argument))
                .map(
                    url -> {
                      final boolean automatic =
                          analysis.getPageTitle().namespace() != CommonNamespaces.USER.id
                              && url.attributes().isEmpty()
                              && url.fragment() == null
                              && analysis
                                  .normalizeTitle(url.title(), CommonNamespaces.MAIN.id)
                                  .filter(title -> title.equals(image))
                                  .isPresent();
                      return new CheckError(
                          ALGORITHM_NUMBER,
                          parameter.begin() - 1,
                          parameter.end(),
                          List.of(new Replacement("", automatic)));
                    }));
  }

  private static boolean isLinkToHost(final PageAnalysis analysis, final InternalLinkElement link) {
    final String target = link.target().trim().toLowerCase(Locale.ROOT);
    return analysis.getWiki().hosts().stream().anyMatch(target::startsWith);
  }
}
