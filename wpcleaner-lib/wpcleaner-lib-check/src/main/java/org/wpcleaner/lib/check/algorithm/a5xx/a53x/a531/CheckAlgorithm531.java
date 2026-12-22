package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a531;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateGroups;

@Component
public class CheckAlgorithm531 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 531;
  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String PARAMETER_GROUPS = "groups";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<Set<PageTitle>> cachedProhibitedTemplates =
      new WikiCacheKey<>(this::findProhibitedTemplates);

  public CheckAlgorithm531(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WPCleanerConfigurationRepository wpcleanerRepository,
      final NamespaceRepository namespaceRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wpcleanerRepository = wpcleanerRepository;
    this.namespaceRepository = namespaceRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<ClosedTagElement> references = ReferenceTags.findClosed(analysis);
    if (references.isEmpty()) {
      return List.of();
    }
    final List<CheckError> errors = new ArrayList<>(findNestedReferences(references));
    errors.addAll(findProhibitedTemplates(analysis, references));
    errors.sort(Element.COMPARATOR);
    return errors;
  }

  private static List<CheckError> findNestedReferences(final List<ClosedTagElement> references) {
    final List<CheckError> errors = new ArrayList<>();
    int lastEnd = 0;
    for (final ClosedTagElement reference : references) {
      if (reference.begin() < lastEnd) {
        errors.add(createError(reference));
      }
      lastEnd = Math.max(lastEnd, reference.end());
    }
    return errors;
  }

  private List<CheckError> findProhibitedTemplates(
      final PageAnalysis analysis, final List<ClosedTagElement> references) {
    final Set<PageTitle> prohibitedTemplates =
        wikiCacheRepository.getCached(analysis.getWiki(), cachedProhibitedTemplates);
    if (prohibitedTemplates.isEmpty()) {
      return List.of();
    }
    return analysis.getTemplates().stream()
        .filter(template -> prohibitedTemplates.contains(template.title()))
        .filter(template -> template.isInsideOne(references))
        .map(CheckAlgorithm531::createError)
        .toList();
  }

  private Set<PageTitle> findProhibitedTemplates(final WikiDefinition wiki) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER);
    final TemplateGroups groups = TemplateGroups.of(wpcleanerRepository.getConfiguration(wiki));
    return namespaceRepository
        .getTitleNormalizer(wiki)
        .normalizeTemplateTitles(
            configuration.getTemplateNames(PARAMETER_TEMPLATES, PARAMETER_GROUPS, groups));
  }

  private static CheckError createError(final Element element) {
    return new CheckError(ALGORITHM_NUMBER, element.begin(), element.end(), List.of());
  }
}
