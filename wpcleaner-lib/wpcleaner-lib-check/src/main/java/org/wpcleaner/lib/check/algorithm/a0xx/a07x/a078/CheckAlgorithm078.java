package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a078;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.DeletedArea;
import org.wpcleaner.lib.check.algorithm.GroupedReference;
import org.wpcleaner.lib.check.algorithm.ReferencesTemplates;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm078 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 78;
  private static final String PARAMETER_TEMPLATES = "templates";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<ReferencesTemplates> cachedReferencesTemplates =
      new WikiCacheKey<>(this::createReferencesTemplates);

  public CheckAlgorithm078(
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
    if (analysis.getPageTitle().namespace() % 2 != 0) {
      return List.of();
    }
    final Map<String, List<Element>> referencesByGroup =
        Stream.concat(findReferencesTags(analysis), findReferencesTemplates(analysis))
            .sorted(Comparator.comparingInt(GroupedReferences::begin))
            .collect(
                Collectors.groupingBy(
                    GroupedReferences::group,
                    LinkedHashMap::new,
                    Collectors.mapping(GroupedReferences::element, Collectors.toList())));
    final Map<String, List<Integer>> refsByGroup = findRefBegins(analysis);
    return referencesByGroup.entrySet().stream()
        .flatMap(
            entry ->
                splitByRefs(entry.getValue(), refsByGroup.getOrDefault(entry.getKey(), List.of()))
                    .stream())
        .flatMap(
            references -> {
              final Element kept = references.getLast();
              return references.stream()
                  .filter(element -> !element.equals(kept))
                  .map(element -> createError(analysis.getText(), element, kept));
            })
        .sorted(Comparator.comparingInt(CheckError::begin))
        .toList();
  }

  private static Stream<GroupedReferences> findReferencesTags(final PageAnalysis analysis) {
    return analysis.getTags().stream()
        .filter(tag -> tag.kind() != TagKind.END)
        .filter(tag -> tag.is(WikiTagType.REFERENCES))
        .map(
            tag ->
                new GroupedReferences(
                    GroupedReference.findGroup(tag),
                    analysis.getCompleteTags().stream()
                        .filter(completeTag -> completeTag.startTag().equals(tag))
                        .<Element>map(completeTag -> completeTag)
                        .findFirst()
                        .orElse(tag)));
  }

  private static Map<String, List<Integer>> findRefBegins(final PageAnalysis analysis) {
    return analysis.getTags().stream()
        .filter(tag -> tag.kind() != TagKind.END)
        .filter(tag -> tag.is(WikiTagType.REF))
        .collect(
            Collectors.groupingBy(
                GroupedReference::findGroup,
                Collectors.mapping(TagElement::begin, Collectors.toList())));
  }

  private static List<List<Element>> splitByRefs(
      final List<Element> references, final List<Integer> refBegins) {
    final List<List<Element>> runs = new ArrayList<>();
    final List<Element> run = new ArrayList<>();
    for (final Element element : references) {
      if (!run.isEmpty() && hasRefBetween(refBegins, run.getLast(), element)) {
        runs.add(List.copyOf(run));
        run.clear();
      }
      run.add(element);
    }
    runs.add(List.copyOf(run));
    return runs;
  }

  private static boolean hasRefBetween(
      final List<Integer> refBegins, final Element previous, final Element next) {
    return refBegins.stream().anyMatch(begin -> begin >= previous.end() && begin < next.begin());
  }

  private Stream<GroupedReferences> findReferencesTemplates(final PageAnalysis analysis) {
    return wikiCacheRepository
        .getCached(analysis.getWiki(), cachedReferencesTemplates)
        .findTemplates(analysis)
        .stream()
        .map(template -> new GroupedReferences(GroupedReference.DEFAULT_GROUP, template));
  }

  private ReferencesTemplates createReferencesTemplates(final WikiDefinition wiki) {
    return ReferencesTemplates.of(
        checkWikiRepository
            .getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER)
            .getUnsplitStrings(PARAMETER_TEMPLATES),
        namespaceRepository.getTitleNormalizer(wiki));
  }

  private static CheckError createError(
      final String text, final Element element, final Element kept) {
    final DeletedArea area = DeletedArea.of(text, element);
    return new CheckError(
        ALGORITHM_NUMBER,
        area.begin(),
        area.end(),
        CheckErrorStatus.ERROR,
        List.of(new Replacement("", false)),
        List.of(new RelatedArea(kept.begin(), kept.end(), GT._T("Kept reference list"))));
  }

  private record GroupedReferences(String group, Element element) {
    int begin() {
      return element.begin();
    }
  }
}
