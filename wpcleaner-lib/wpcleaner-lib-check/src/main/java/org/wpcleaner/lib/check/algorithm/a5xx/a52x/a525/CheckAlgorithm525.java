package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a525;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagBuilder;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.Outermost;
import org.wpcleaner.lib.check.algorithm.tag.AnchorTemplate;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm525 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 525;
  private static final String ANCHOR_REPLACED_BY_MEDIAWIKI_PREFIX = "mw";
  private static final String CITATION_PREFIX = "cite";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<List<AnchorTemplate>> cachedAnchorTemplates =
      new WikiCacheKey<>(this::createAnchorTemplates);

  public CheckAlgorithm525(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (!analysis.getPageTitle().isInMainNamespace()) {
      return List.of();
    }
    final List<AnchorTemplate> anchorTemplates =
        wikiCacheRepository.getCached(analysis.getWiki(), cachedAnchorTemplates);
    final List<AssessedSpan> uselessSpans =
        analysis.getClosedTags(HtmlTagType.SPAN).stream()
            .map(
                span ->
                    new AssessedSpan(span, SpanAssessment.of(span.startTag(), analysis.getWiki())))
            .filter(span -> span.assessment().useless())
            .toList();
    return Outermost.of(uselessSpans).stream()
        .map(span -> createError(analysis, span.span(), span.assessment(), anchorTemplates))
        .toList();
  }

  private static CheckError createError(
      final PageAnalysis analysis,
      final ClosedTagElement span,
      final SpanAssessment assessment,
      final List<AnchorTemplate> anchorTemplates) {
    final List<Suggestion> suggestions = new ArrayList<>();
    if (span.element() instanceof final CompleteTagElement complete) {
      final String content =
          analysis.getText().substring(complete.startTag().end(), complete.endTag().begin());
      assessment
          .id()
          .ifPresent(
              id ->
                  suggestions.addAll(
                      anchorSuggestions(
                          id,
                          content,
                          assessment.hasOnlyAnchor(complete.startTag()),
                          anchorTemplates)));
      suggestions.add(
          new Replacement(
              isBeforeReferenceEnd(analysis, complete) ? content.trim() : content,
              GT._T(
                  "Remove %s tags", TagBuilder.from(HtmlTagType.SPAN.getNormalizedName()).build()),
              assessment.onlyGarbageAttributes()));
    } else {
      suggestions.add(new Replacement("", false));
    }
    return new CheckError(
        ALGORITHM_NUMBER,
        span.begin(),
        span.end(),
        assessment.anchorOrStyleClass() ? CheckErrorStatus.WARNING : CheckErrorStatus.ERROR,
        suggestions,
        List.of());
  }

  private static boolean isBeforeReferenceEnd(
      final PageAnalysis analysis, final CompleteTagElement span) {
    return analysis.getTags().stream()
        .anyMatch(
            tag ->
                tag.is(WikiTagType.REF) && tag.kind() == TagKind.END && tag.begin() == span.end());
  }

  private static List<Suggestion> anchorSuggestions(
      final String id,
      final String content,
      final boolean onlyAnchor,
      final List<AnchorTemplate> anchorTemplates) {
    if (anchorTemplates.isEmpty()) {
      return List.of(new Information(GT._T("Use an anchor template?")));
    }
    final boolean generatedId =
        id.startsWith(ANCHOR_REPLACED_BY_MEDIAWIKI_PREFIX) || id.startsWith(CITATION_PREFIX);
    return anchorTemplates.stream()
        .<Suggestion>map(
            anchor ->
                new Replacement(
                    anchor.build(id) + content, onlyAnchor && anchor.automatic() && !generatedId))
        .toList();
  }

  private List<AnchorTemplate> createAnchorTemplates(final WikiDefinition wiki) {
    return AnchorTemplate.read(
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER),
        wpcleanerRepository.getConfiguration(wiki));
  }
}
