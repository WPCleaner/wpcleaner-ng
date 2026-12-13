package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a111;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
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

  public CheckAlgorithm111(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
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
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final List<Map<String, String>> templates =
        configuration.getFieldValues(PARAMETER_TEMPLATES, TEMPLATE_FIELDS);
    return (templates.isEmpty()
            ? configuration.getFieldValues(PARAMETER_REFERENCES_TEMPLATES, TEMPLATE_FIELDS)
            : templates)
        .stream().flatMap(fields -> findTemplates(analysis, fields));
  }

  private static Stream<ReferencesList> findTemplates(
      final PageAnalysis analysis, final Map<String, String> fields) {
    final Optional<String> group =
        Optional.ofNullable(fields.get(GROUP_FIELD))
            .map(String::trim)
            .filter(name -> !name.isEmpty());
    return Optional.ofNullable(fields.get(TEMPLATE_FIELD)).stream()
        .flatMap(name -> analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id).stream())
        .flatMap(
            title ->
                analysis.getTemplates().stream()
                    .filter(template -> title.equals(template.title()))
                    .map(template -> new ReferencesList(group, template)));
  }

  private record ReferencesList(Optional<String> group, Element element) {
    boolean displays(final String referenceGroup) {
      return group.isEmpty() || group.get().equals(referenceGroup);
    }
  }
}
