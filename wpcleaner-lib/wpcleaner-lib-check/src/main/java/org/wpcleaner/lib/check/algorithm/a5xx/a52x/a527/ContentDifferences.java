package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a527;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.reference.KeptReferenceSelector;
import org.wpcleaner.lib.check.algorithm.reference.Reference;
import org.wpcleaner.lib.check.algorithm.reference.ReferenceLocation;

record ContentDifferences(
    List<DefinedReference> references, List<TemplateElement> templates, boolean automaticAllowed) {

  ContentDifferences {
    references = List.copyOf(references);
    templates = List.copyOf(templates);
  }

  List<CheckError> createErrors() {
    if (hasDifferentContents()) {
      final Collection<List<DefinedReference>> equivalentReferences = groupEquivalentReferences();
      if (equivalentReferences.size() == 1) {
        return createShortReferenceErrors();
      }
      return references.stream()
          .skip(1)
          .map(reference -> createDifferentContentError(reference, equivalentReferences))
          .toList();
    }
    if (hasSameRawContents()) {
      return List.of();
    }
    return references.stream()
        .filter(DefinedReference::hasSurroundingSpaces)
        .map(ContentDifferences::createSurroundingSpacesError)
        .toList();
  }

  private boolean hasSameRawContents() {
    return references.stream().map(DefinedReference::rawContent).distinct().count() == 1;
  }

  private boolean hasDifferentContents() {
    return references.stream().map(DefinedReference::content).distinct().count() > 1;
  }

  private Collection<List<DefinedReference>> groupEquivalentReferences() {
    return references.stream()
        .collect(
            Collectors.groupingBy(
                reference -> ContentStructure.of(reference, templates),
                LinkedHashMap::new,
                Collectors.toList()))
        .values();
  }

  private List<CheckError> createShortReferenceErrors() {
    final DefinedReference kept = selectKeptReference(references);
    final List<DefinedReference> replaced =
        references.stream().filter(reference -> !reference.equals(kept)).toList();
    final boolean automatic =
        automaticAllowed && replaced.stream().noneMatch(ContentDifferences::isInReferencesList);
    return replaced.stream()
        .map(
            reference ->
                new CheckError(
                    CheckAlgorithm527.ALGORITHM_NUMBER,
                    reference.element().begin(),
                    reference.element().end(),
                    CheckErrorStatus.ERROR,
                    List.of(new Replacement(shortReference(kept), automatic)),
                    List.of(keptArea(kept))))
        .toList();
  }

  private static boolean isInReferencesList(final DefinedReference reference) {
    final ReferenceLocation location = reference.reference().location();
    return location == ReferenceLocation.REFERENCES_TAG
        || location == ReferenceLocation.REFERENCES_TEMPLATE;
  }

  private static DefinedReference selectKeptReference(final List<DefinedReference> candidates) {
    return KeptReferenceSelector.select(
            candidates.stream().map(DefinedReference::reference).toList())
        .flatMap(
            kept ->
                candidates.stream()
                    .filter(reference -> reference.reference().equals(kept))
                    .findFirst())
        .orElseGet(candidates::getFirst);
  }

  private static String shortReference(final DefinedReference kept) {
    final Reference reference = kept.reference();
    return Reference.closedTag(reference.group(), Objects.requireNonNull(reference.name()));
  }

  private static RelatedArea keptArea(final DefinedReference kept) {
    return new RelatedArea(kept.element().begin(), kept.element().end(), GT._T("Kept reference"));
  }

  private CheckError createDifferentContentError(
      final DefinedReference reference,
      final Collection<List<DefinedReference>> equivalentReferences) {
    final DefinedReference first = references.getFirst();
    final List<Suggestion> suggestions = new ArrayList<>();
    final List<RelatedArea> relatedAreas = new ArrayList<>();
    relatedAreas.add(
        new RelatedArea(
            first.element().begin(),
            first.element().end(),
            GT._T("First reference with this name")));
    equivalentReferences.stream()
        .filter(equivalents -> equivalents.size() > 1 && equivalents.contains(reference))
        .map(ContentDifferences::selectKeptReference)
        .filter(kept -> !kept.equals(reference))
        .forEach(
            kept -> {
              suggestions.add(new Replacement(shortReference(kept), false));
              if (!kept.equals(first)) {
                relatedAreas.add(keptArea(kept));
              }
            });
    references.stream()
        .map(DefinedReference::content)
        .distinct()
        .filter(content -> !content.equals(reference.content()))
        .<Suggestion>map(content -> new Information(GT._T("Other content: %s", content)))
        .forEach(suggestions::add);
    return new CheckError(
        CheckAlgorithm527.ALGORITHM_NUMBER,
        reference.element().begin(),
        reference.element().end(),
        CheckErrorStatus.ERROR,
        suggestions,
        relatedAreas);
  }

  private static CheckError createSurroundingSpacesError(final DefinedReference reference) {
    return new CheckError(
        CheckAlgorithm527.ALGORITHM_NUMBER,
        reference.element().begin(),
        reference.element().end(),
        List.of(new Replacement(reference.withTrimmedContent(), GT._T("Trim text"), true)));
  }
}
