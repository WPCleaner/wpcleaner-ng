package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a515;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.prop.linkshere.ApiLinksHere;
import org.wpcleaner.api.api.query.prop.linkshere.LinkHere;
import org.wpcleaner.api.api.query.prop.linkshere.LinksHereParameters.Properties;
import org.wpcleaner.api.api.query.prop.linkshere.LinksHereParameters.Show;
import org.wpcleaner.api.api.query.prop.linkshere.LinksHereQuery;
import org.wpcleaner.api.api.query.prop.linkshere.Page;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.PageDataRetriever;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Service
public class RedirectsToPageRetriever implements PageDataRetriever {

  private static final LinksHereQuery REDIRECTS_ONLY =
      LinksHereQuery.emptyBuilder()
          .limit(Limit.max())
          .properties(Set.of(Properties.TITLE))
          .show(Set.of(Show.REDIRECT))
          .build();

  private final ApiLinksHere apiLinksHere;
  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final NamespaceRepository namespaceRepository;

  public RedirectsToPageRetriever(
      final ApiLinksHere apiLinksHere,
      final CheckWikiConfigurationRepository checkWikiRepository,
      final NamespaceRepository namespaceRepository) {
    this.apiLinksHere = apiLinksHere;
    this.checkWikiRepository = checkWikiRepository;
    this.namespaceRepository = namespaceRepository;
  }

  @Override
  public RedirectsToPage retrieve(final WikiDefinition wiki, final String pageTitle) {
    return checkWikiRepository.isActive(wiki, CheckAlgorithm515.ALGORITHM_NUMBER)
        ? titlesOf(
            wiki, apiLinksHere.retrieveLinksHereByTitle(wiki, List.of(pageTitle), REDIRECTS_ONLY))
        : RedirectsToPage.UNKNOWN;
  }

  private RedirectsToPage titlesOf(final WikiDefinition wiki, final List<Page> pages) {
    final PageTitleNormalizer normalizer =
        PageTitleNormalizer.of(namespaceRepository.getNamespaces(wiki));
    return new RedirectsToPage(
        pages.stream()
            .flatMap(page -> page.linksHere().stream())
            .map(LinkHere::title)
            .filter(Objects::nonNull)
            .flatMap(title -> normalizer.normalize(title, CommonNamespaces.MAIN.id).stream())
            .collect(Collectors.toUnmodifiableSet()));
  }
}
