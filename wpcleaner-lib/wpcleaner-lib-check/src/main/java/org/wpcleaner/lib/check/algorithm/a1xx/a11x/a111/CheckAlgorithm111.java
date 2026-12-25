package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a111;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.GroupedReference;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm111 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 111;
  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String PARAMETER_REFERENCES_TEMPLATES = "references_templates";
  private static final String TEMPLATE_FIELD = "template";
  private static final String GROUP_FIELD = "group";
  private static final List<String> TEMPLATE_FIELDS = List.of(TEMPLATE_FIELD, GROUP_FIELD);

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<Map<PageTitle, List<Optional<String>>>> cachedGroupsByTemplate =
      new WikiCacheKey<>(this::createGroupsByTemplate);

  public CheckAlgorithm111(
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
    final List<ReferencesList> referencesLists =
        Stream.concat(findReferencesTags(analysis), findReferencesTemplates(analysis)).toList();
    return findReferences(analysis)
        .filter(reference -> isAfterAnyList(reference, referencesLists))
        .filter(reference -> !isDisplayedByLaterList(reference, referencesLists))
        .map(
            reference ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    reference.element().begin(),
                    reference.element().end(),
                    List.of()))
        .toList();
  }

  private static boolean isAfterAnyList(
      final GroupedReference reference, final List<ReferencesList> referencesLists) {
    return referencesLists.stream()
        .anyMatch(list -> list.element().end() <= reference.element().begin());
  }

  private static boolean isDisplayedByLaterList(
      final GroupedReference reference, final List<ReferencesList> referencesLists) {
    return referencesLists.stream()
        .filter(list -> list.displays(reference.group()))
        .anyMatch(list -> list.element().end() > reference.element().end());
  }

  private static Stream<GroupedReference> findReferences(final PageAnalysis analysis) {
    return GroupedReference.ofTags(analysis, WikiTagType.REF)
        .sorted((first, second) -> Element.COMPARATOR.compare(first.element(), second.element()));
  }

  private static Stream<ReferencesList> findReferencesTags(final PageAnalysis analysis) {
    return GroupedReference.ofTags(analysis, WikiTagType.REFERENCES)
        .map(tag -> new ReferencesList(Optional.of(tag.group()), tag.element()));
  }

  private Stream<ReferencesList> findReferencesTemplates(final PageAnalysis analysis) {
    final Map<PageTitle, List<Optional<String>>> groupsByTemplate =
        wikiCacheRepository.getCached(analysis.getWiki(), cachedGroupsByTemplate);
    return analysis.getTemplates().stream()
        .flatMap(
            template ->
                groupsByTemplate.getOrDefault(template.title(), List.of()).stream()
                    .map(group -> new ReferencesList(group, template)));
  }

  private Map<PageTitle, List<Optional<String>>> createGroupsByTemplate(final WikiDefinition wiki) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER);
    final List<Map<String, String>> templates =
        configuration.getFieldValues(PARAMETER_TEMPLATES, TEMPLATE_FIELDS);
    final PageTitleNormalizer titleNormalizer = namespaceRepository.getTitleNormalizer(wiki);
    return Map.copyOf(
        (templates.isEmpty()
                ? configuration.getFieldValues(PARAMETER_REFERENCES_TEMPLATES, TEMPLATE_FIELDS)
                : templates)
            .stream()
                .flatMap(fields -> toConfiguredTemplate(fields, titleNormalizer).stream())
                .collect(
                    Collectors.groupingBy(
                        ConfiguredTemplate::title,
                        Collectors.mapping(
                            ConfiguredTemplate::group, Collectors.toUnmodifiableList()))));
  }

  private static Optional<ConfiguredTemplate> toConfiguredTemplate(
      final Map<String, String> fields, final PageTitleNormalizer titleNormalizer) {
    final Optional<String> group =
        Optional.ofNullable(fields.get(GROUP_FIELD))
            .map(String::trim)
            .filter(name -> !name.isEmpty());
    return Optional.ofNullable(fields.get(TEMPLATE_FIELD))
        .flatMap(titleNormalizer::normalizeTemplateTitle)
        .map(title -> new ConfiguredTemplate(title, group));
  }

  private record ConfiguredTemplate(PageTitle title, Optional<String> group) {}

  private record ReferencesList(Optional<String> group, Element element) {
    boolean displays(final String referenceGroup) {
      return group.isEmpty() || group.get().equals(referenceGroup);
    }
  }
}
