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
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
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
import org.wpcleaner.lib.check.algorithm.reference.Reference;
import org.wpcleaner.lib.check.algorithm.reference.ReferenceCollector;
import org.wpcleaner.lib.check.algorithm.reference.ReferencesElement;
import org.wpcleaner.lib.check.algorithm.reference.ReferencesTemplateDefinitions;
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
    final List<ReferencesElement> referencesElements = collector.findReferencesElements();
    final List<List<List<Reference>>> runsOfSameReferences =
        findRunsOfSameReferences(references, referencesElements);
    final List<CheckError> separatedErrors =
        runsOfSameReferences.stream()
            .flatMap(runs -> createSeparatedErrors(runs, referencesElements))
            .sorted(Comparator.comparingInt(CheckError::begin))
            .toList();
    final List<List<Reference>> duplicates =
        runsOfSameReferences.stream()
            .flatMap(List::stream)
            .filter(sameReferences -> sameReferences.size() > 1)
            .toList();
    if (duplicates.isEmpty()) {
      return separatedErrors;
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
    return Stream.concat(
            duplicates.stream()
                .flatMap(
                    duplicate ->
                        KeptReferenceSelector.select(duplicate)
                            .map(
                                kept ->
                                    createErrors(
                                        analysis.getText(),
                                        duplicate,
                                        kept,
                                        references,
                                        automaticAllowed))
                            .orElseGet(() -> createErrors(duplicate, unnamedSuggestions))),
            separatedErrors.stream())
        .distinct()
        .sorted(Comparator.comparingInt(CheckError::begin))
        .toList();
  }

  private static List<List<List<Reference>>> findRunsOfSameReferences(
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
        .map(sameReferences -> splitByReferencesElements(sameReferences, referencesElements))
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
    return findReferencesElementsBetween(referencesElements, previous, next).findAny().isPresent();
  }

  private static Stream<Element> findReferencesElementsBetween(
      final List<ReferencesElement> referencesElements,
      final Reference previous,
      final Reference next) {
    return referencesElements.stream()
        .filter(referencesElement -> referencesElement.group().equals(next.group()))
        .map(ReferencesElement::element)
        .filter(element -> element.begin() >= previous.end() && element.end() <= next.begin());
  }

  private static Stream<CheckError> createSeparatedErrors(
      final List<List<Reference>> runs, final List<ReferencesElement> referencesElements) {
    return IntStream.range(1, runs.size())
        .filter(index -> runs.get(index).size() == 1)
        .mapToObj(
            index ->
                createSeparatedError(
                    runs.get(index - 1).getLast(), runs.get(index).getFirst(), referencesElements));
  }

  private static CheckError createSeparatedError(
      final Reference previous,
      final Reference reference,
      final List<ReferencesElement> referencesElements) {
    return new CheckError(
        ALGORITHM_NUMBER,
        reference.begin(),
        reference.end(),
        CheckErrorStatus.FALSE_POSITIVE,
        List.of(),
        Stream.concat(
                Stream.of(
                    new RelatedArea(previous.begin(), previous.end(), GT._T("Same reference"))),
                findReferencesElementsBetween(referencesElements, previous, reference)
                    .map(
                        element ->
                            new RelatedArea(
                                element.begin(), element.end(), GT._T("List of references"))))
            .toList());
  }

  private static Stream<CheckError> createErrors(
      final String text,
      final List<Reference> duplicate,
      final Reference kept,
      final List<Reference> references,
      final boolean automaticAllowed) {
    final String keptName = Objects.requireNonNull(kept.name());
    final String chosenName = KeptReferenceSelector.selectName(duplicate, kept);
    final boolean keptNameChosen = keptName.equals(chosenName);
    final String replacement = Reference.closedTag(kept.group(), chosenName);
    final RelatedArea keptArea = new RelatedArea(kept.begin(), kept.end(), GT._T("Kept reference"));
    final Stream<CheckError> duplicateErrors =
        duplicate.stream()
            .filter(reference -> !reference.equals(kept))
            .flatMap(
                reference -> {
                  final String name = reference.name();
                  if (name == null) {
                    return Stream.of(
                        createError(reference, replacement, automaticAllowed, keptArea));
                  }
                  if (name.equals(chosenName)) {
                    return Stream.of(
                        createError(
                            reference, replacement, automaticAllowed && keptNameChosen, keptArea));
                  }
                  final List<Reference> sameNameReferences = findShortReferences(references, name);
                  return Stream.concat(
                      Stream.of(
                          createError(
                              reference,
                              replacement,
                              automaticAllowed && sameNameReferences.isEmpty(),
                              keptArea)),
                      createShortReferenceErrors(
                          sameNameReferences, replacement, automaticAllowed, keptArea));
                });
    if (keptNameChosen) {
      return duplicateErrors;
    }
    final List<Reference> keptNameReferences = findShortReferences(references, keptName);
    return Stream.of(
            Stream.of(
                createRenameError(
                    text, kept, chosenName, automaticAllowed && keptNameReferences.isEmpty())),
            createShortReferenceErrors(keptNameReferences, replacement, automaticAllowed, keptArea),
            duplicateErrors)
        .flatMap(Function.identity());
  }

  private static List<Reference> findShortReferences(
      final List<Reference> references, final String name) {
    return references.stream()
        .filter(reference -> name.equals(reference.name()) && !reference.hasContent())
        .toList();
  }

  private static Stream<CheckError> createShortReferenceErrors(
      final List<Reference> shortReferences,
      final String replacement,
      final boolean automatic,
      final RelatedArea keptArea) {
    return shortReferences.stream()
        .map(reference -> createError(reference, replacement, automatic, keptArea));
  }

  private static CheckError createRenameError(
      final String text, final Reference kept, final String chosenName, final boolean automatic) {
    return new CheckError(
        ALGORITHM_NUMBER,
        kept.begin(),
        kept.end(),
        CheckErrorStatus.ERROR,
        List.of(
            new Replacement(
                Reference.openTag(kept.group(), chosenName)
                    + text.substring(kept.startTag().end(), kept.end()),
                automatic)),
        List.of());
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
