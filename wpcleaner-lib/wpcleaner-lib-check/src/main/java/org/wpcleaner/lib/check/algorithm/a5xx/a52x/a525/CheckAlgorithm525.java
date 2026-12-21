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
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.tag.AnchorTemplate;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm525 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 525;
  private static final String ANCHOR_REPLACED_BY_MEDIAWIKI_PREFIX = "mw";
  private static final String CITATION_PREFIX = "cite";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;

  public CheckAlgorithm525(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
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
        AnchorTemplate.read(
            checkWikiRepository.getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER),
            wpcleanerRepository.getConfiguration(analysis.getWiki()));
    final List<CheckError> errors = new ArrayList<>();
    int lastEnd = 0;
    for (final ClosedTagElement span : analysis.getClosedTags(HtmlTagType.SPAN)) {
      final SpanAssessment assessment = SpanAssessment.of(span.startTag(), analysis.getWiki());
      if (assessment.useless() && span.begin() >= lastEnd) {
        errors.add(createError(analysis, span, assessment, anchorTemplates));
        lastEnd = span.end();
      }
    }
    return errors;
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
    return new CheckError(ALGORITHM_NUMBER, span.begin(), span.end(), suggestions);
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
}
