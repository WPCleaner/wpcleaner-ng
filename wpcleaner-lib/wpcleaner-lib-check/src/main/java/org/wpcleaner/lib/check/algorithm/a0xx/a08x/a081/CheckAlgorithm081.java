package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a081;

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
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateGroups;

@Component
public class CheckAlgorithm081 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 81;
  private static final String PARAMETER_AUTOMATIC_TITLE = "automatic_title";
  private static final String PARAMETER_NAME_PREFIX = "name_prefix";
  private static final String PARAMETER_TEMPLATE_PARAMS = "template_params";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WPCleanerConfigurationRepository wpcleanerRepository;

  public CheckAlgorithm081(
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
    if (analysis.getPageTitle().namespace() % 2 != 0
        || !ReferenceCollector.hasSeveralCompleteRefs(analysis)) {
      return List.of();
    }
    final WPCleanerConfiguration wpcleanerConfiguration =
        wpcleanerRepository.getConfiguration(analysis.getWiki());
    final ReferencesTemplateDefinitions referencesTemplates =
        ReferencesTemplateDefinitions.of(
            analysis, wpcleanerConfiguration.getLines(WPCleanerParameter.REFERENCES_TEMPLATES));
    final ReferenceCollector collector = new ReferenceCollector(analysis, referencesTemplates);
    final List<Reference> references = collector.findReferences();
    final List<List<Reference>> duplicates =
        findDuplicates(references, collector.findReferencesElements());
    if (duplicates.isEmpty()) {
      return List.of();
    }
    final boolean automaticAllowed =
        !referencesTemplates.isEmpty()
            && analysis.getPageTitle().namespace() != CommonNamespaces.USER.id;
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final UnnamedReferenceSuggestions unnamedSuggestions =
        new UnnamedReferenceSuggestions(
            analysis,
            references,
            configuration.getTemplateParameterLists(
                PARAMETER_TEMPLATE_PARAMS,
                TemplateGroups.of(
                    wpcleanerConfiguration.getLines(WPCleanerParameter.TEMPLATE_GROUPS))),
            configuration.getString(PARAMETER_NAME_PREFIX).orElse(""),
            automaticAllowed && configuration.getBoolean(PARAMETER_AUTOMATIC_TITLE));
    return duplicates.stream()
        .flatMap(
            duplicate ->
                KeptReferenceSelector.select(duplicate)
                    .map(kept -> createErrors(duplicate, kept, references, automaticAllowed))
                    .orElseGet(() -> createErrors(duplicate, unnamedSuggestions)))
        .distinct()
        .sorted(Comparator.comparingInt(CheckError::begin))
        .toList();
  }

  private static List<List<Reference>> findDuplicates(
      final List<Reference> references, final List<ReferencesElement> referencesElements) {
    final Map<DuplicateKey, List<Reference>> referencesByKey =
        references.stream()
            .filter(Reference::hasContent)
            .collect(
                Collectors.groupingBy(
                    reference -> new DuplicateKey(reference.group(), reference.content()),
                    LinkedHashMap::new,
                    Collectors.toList()));
    return referencesByKey.values().stream()
        .filter(sameReferences -> sameReferences.size() > 1)
        .flatMap(
            sameReferences ->
                splitByReferencesElements(sameReferences, referencesElements).stream())
        .filter(sameReferences -> sameReferences.size() > 1)
        .toList();
  }

  private static List<List<Reference>> splitByReferencesElements(
      final List<Reference> references, final List<ReferencesElement> referencesElements) {
    final List<List<Reference>> runs = new ArrayList<>();
    final List<Reference> run = new ArrayList<>();
    for (final Reference reference : references) {
      if (!run.isEmpty()
          && hasReferencesElementBetween(referencesElements, run.getLast(), reference)) {
        runs.add(List.copyOf(run));
        run.clear();
      }
      run.add(reference);
    }
    runs.add(List.copyOf(run));
    return runs;
  }

  private static boolean hasReferencesElementBetween(
      final List<ReferencesElement> referencesElements,
      final Reference previous,
      final Reference next) {
    return referencesElements.stream()
        .filter(referencesElement -> referencesElement.group().equals(next.group()))
        .map(ReferencesElement::element)
        .anyMatch(element -> element.begin() >= previous.end() && element.end() <= next.begin());
  }

  private static Stream<CheckError> createErrors(
      final List<Reference> duplicate,
      final Reference kept,
      final List<Reference> references,
      final boolean automaticAllowed) {
    final String keptName = Objects.requireNonNull(kept.name());
    final String replacement = Reference.closedTag(kept.group(), keptName);
    final RelatedArea keptArea = new RelatedArea(kept.begin(), kept.end(), GT._T("Kept reference"));
    return duplicate.stream()
        .filter(reference -> !reference.equals(kept))
        .flatMap(
            reference -> {
              final String name = reference.name();
              if (name == null || name.equals(keptName)) {
                return Stream.of(createError(reference, replacement, automaticAllowed, keptArea));
              }
              final List<Reference> sameNameReferences =
                  references.stream()
                      .filter(other -> name.equals(other.name()) && !other.hasContent())
                      .toList();
              return Stream.concat(
                  Stream.of(
                      createError(
                          reference,
                          replacement,
                          automaticAllowed && sameNameReferences.isEmpty(),
                          keptArea)),
                  sameNameReferences.stream()
                      .map(other -> createError(other, replacement, automaticAllowed, keptArea)));
            });
  }

  private static CheckError createError(
      final Reference reference,
      final String replacement,
      final boolean automatic,
      final RelatedArea keptArea) {
    return new CheckError(
        ALGORITHM_NUMBER,
        reference.begin(),
        reference.end(),
        CheckErrorStatus.ERROR,
        List.of(new Replacement(replacement, automatic)),
        List.of(keptArea));
  }

  private static Stream<CheckError> createErrors(
      final List<Reference> duplicate, final UnnamedReferenceSuggestions unnamedSuggestions) {
    final Reference first = duplicate.getFirst();
    return duplicate.stream()
        .map(
            reference ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    reference.begin(),
                    reference.end(),
                    reference.equals(first) ? unnamedSuggestions.create(first) : List.of()));
  }

  private record DuplicateKey(String group, String content) {}
}
