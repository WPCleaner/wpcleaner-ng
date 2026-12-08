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
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.DeletedArea;
import org.wpcleaner.lib.check.algorithm.ReferencesTemplates;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm078 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 78;
  private static final String PARAMETER_TEMPLATES = "templates";
  private static final String GROUP = "group";
  private static final String DEFAULT_GROUP = "";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm078(final CheckWikiConfigurationRepository checkWikiRepository) {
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
    final String references = WikiTagType.REFERENCES.getNormalizedName();
    return analysis.getTags().stream()
        .filter(tag -> tag.kind() != TagKind.END)
        .filter(tag -> references.equals(tag.normalizedName()))
        .map(
            tag ->
                new GroupedReferences(
                    findGroup(tag),
                    analysis.getCompleteTags().stream()
                        .filter(completeTag -> completeTag.startTag().equals(tag))
                        .<Element>map(completeTag -> completeTag)
                        .findFirst()
                        .orElse(tag)));
  }

  private static Map<String, List<Integer>> findRefBegins(final PageAnalysis analysis) {
    final String ref = WikiTagType.REF.getNormalizedName();
    return analysis.getTags().stream()
        .filter(tag -> tag.kind() != TagKind.END)
        .filter(tag -> ref.equals(tag.normalizedName()))
        .collect(
            Collectors.groupingBy(
                CheckAlgorithm078::findGroup,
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

  private static String findGroup(final TagElement tag) {
    return tag.attributes().stream()
        .filter(attribute -> GROUP.equalsIgnoreCase(attribute.name()))
        .map(TagAttribute::value)
        .filter(Objects::nonNull)
        .map(String::trim)
        .findFirst()
        .orElse(DEFAULT_GROUP);
  }

  private Stream<GroupedReferences> findReferencesTemplates(final PageAnalysis analysis) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    return ReferencesTemplates.of(analysis, configuration.getUnsplitStrings(PARAMETER_TEMPLATES))
        .findTemplates(analysis)
        .stream()
        .map(template -> new GroupedReferences(DEFAULT_GROUP, template));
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
