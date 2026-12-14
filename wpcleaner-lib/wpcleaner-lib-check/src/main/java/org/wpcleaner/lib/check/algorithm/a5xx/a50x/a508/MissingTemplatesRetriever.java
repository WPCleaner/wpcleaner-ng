package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a508;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.api.query.prop.templates.ApiTemplates;
import org.wpcleaner.api.api.query.prop.templates.Template;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Service
public class MissingTemplatesRetriever {

  private final ApiTemplates apiTemplates;
  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final NamespaceRepository namespaceRepository;

  public MissingTemplatesRetriever(
      final ApiTemplates apiTemplates,
      final CheckWikiConfigurationRepository checkWikiRepository,
      final NamespaceRepository namespaceRepository) {
    this.apiTemplates = apiTemplates;
    this.checkWikiRepository = checkWikiRepository;
    this.namespaceRepository = namespaceRepository;
  }

  public MissingTemplates retrieveMissingTemplatesOf(
      final WikiDefinition wiki, final String pageTitle) {
    return isAlgorithmActive(wiki)
        ? missingAmong(wiki, apiTemplates.retrieveTemplatesByTitle(wiki, List.of(pageTitle), null))
        : MissingTemplates.UNKNOWN;
  }

  private boolean isAlgorithmActive(final WikiDefinition wiki) {
    return checkWikiRepository
        .getConfiguration(wiki)
        .getAlgorithm(CheckAlgorithm508.ALGORITHM_NUMBER)
        .filter(CheckAlgorithmConfiguration::isActive)
        .isPresent();
  }

  private MissingTemplates missingAmong(final WikiDefinition wiki, final List<Template> templates) {
    final PageTitleNormalizer normalizer =
        PageTitleNormalizer.of(namespaceRepository.getNamespaces(wiki));
    return new MissingTemplates(
        templates.stream()
            .filter(Template::missing)
            .filter(template -> template.title() != null)
            .flatMap(
                template ->
                    normalizer.normalize(template.title(), CommonNamespaces.MAIN.id).stream())
            .collect(Collectors.toUnmodifiableSet()));
  }
}
