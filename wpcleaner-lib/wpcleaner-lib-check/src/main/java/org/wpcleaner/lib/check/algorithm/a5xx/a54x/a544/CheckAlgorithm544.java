package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a544;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.namespace.Namespace;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateGroups;

@Component
public class CheckAlgorithm544 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 544;
  private static final String PARAMETER_PAIR_TEMPLATES = "pair_templates";
  private static final String FIELD_CLOSING_TEMPLATES = "closing_templates";
  private static final char NEW_LINE = '\n';

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<TemplatePairs> cachedPairs =
      new WikiCacheKey<>(this::createTemplatePairs);

  public CheckAlgorithm544(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository,
      final NamespaceRepository namespaceRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
    this.namespaceRepository = namespaceRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getTemplates().isEmpty()) {
      return List.of();
    }
    final TemplatePairs pairs = wikiCacheRepository.getCached(analysis.getWiki(), cachedPairs);
    return pairs.findUnclosed(analysis.getTemplates()).stream()
        .map(unclosed -> createError(analysis, unclosed))
        .toList();
  }

  private TemplatePairs createTemplatePairs(final WikiDefinition wiki) {
    return TemplatePairs.of(
        namespaceRepository.getTitleNormalizer(wiki),
        checkWikiRepository
            .getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER)
            .getTemplateLists(
                PARAMETER_PAIR_TEMPLATES, FIELD_CLOSING_TEMPLATES, TemplateGroups.of(List.of())));
  }

  private static CheckError createError(
      final PageAnalysis analysis, final UnclosedTemplate unclosed) {
    final TemplateElement template = unclosed.template();
    final List<Suggestion> suggestions = new ArrayList<>();
    final Optional<CompleteTagElement> center = findCenterOpenedBefore(analysis, template);
    center.ifPresent(tag -> suggestions.add(closeBeforeEndTag(analysis.getText(), unclosed, tag)));
    suggestions.add(viewTemplate(analysis, template.title()));
    return new CheckError(
        ALGORITHM_NUMBER,
        template.begin(),
        center.map(CompleteTagElement::end).orElseGet(template::end),
        suggestions);
  }

  private static Optional<CompleteTagElement> findCenterOpenedBefore(
      final PageAnalysis analysis, final TemplateElement template) {
    return analysis.getCompleteTags(HtmlTagType.CENTER).stream()
        .filter(tag -> tag.startTag().end() <= template.begin())
        .filter(
            tag -> analysis.getText().substring(tag.startTag().end(), template.begin()).isBlank())
        .filter(tag -> template.end() <= tag.endTag().begin())
        .findFirst();
  }

  private static Replacement closeBeforeEndTag(
      final String text, final UnclosedTemplate unclosed, final CompleteTagElement center) {
    final int endTagBegin = center.endTag().begin();
    final String content = text.substring(unclosed.template().begin(), endTagBegin);
    final String endTag = text.substring(endTagBegin, center.end());
    final String closingTemplate = TemplateBuilder.from(unclosed.closingTemplate()).build();
    final String separator =
        text.charAt(endTagBegin - 1) == NEW_LINE ? String.valueOf(NEW_LINE) : "";
    return new Replacement(
        content + closingTemplate + separator + endTag,
        GT._T("Add %s before %s", closingTemplate, endTag),
        false);
  }

  private static ExternalView viewTemplate(final PageAnalysis analysis, final PageTitle title) {
    final String prefix =
        analysis
            .getNamespace(title.namespace())
            .map(Namespace::canonical)
            .map(namespace -> namespace + ":")
            .orElse("");
    return ExternalView.externalViewer(analysis.getWiki().pageUrl(prefix + title.text()));
  }
}
