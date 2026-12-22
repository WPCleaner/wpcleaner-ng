package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a527;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;

record ContentDifferences(List<DefinedReference> references) {

  ContentDifferences {
    references = List.copyOf(references);
  }

  List<CheckError> createErrors() {
    if (hasDifferentContents()) {
      return references.stream().skip(1).map(this::createDifferentContentError).toList();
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

  private CheckError createDifferentContentError(final DefinedReference reference) {
    final DefinedReference first = references.getFirst();
    final List<Suggestion> suggestions =
        references.stream()
            .map(DefinedReference::content)
            .distinct()
            .filter(content -> !content.equals(reference.content()))
            .<Suggestion>map(content -> new Information(GT._T("Other content: %s", content)))
            .toList();
    return new CheckError(
        CheckAlgorithm527.ALGORITHM_NUMBER,
        reference.element().begin(),
        reference.element().end(),
        CheckErrorStatus.ERROR,
        suggestions,
        List.of(
            new RelatedArea(
                first.element().begin(),
                first.element().end(),
                GT._T("First reference with this name"))));
  }

  private static CheckError createSurroundingSpacesError(final DefinedReference reference) {
    return new CheckError(
        CheckAlgorithm527.ALGORITHM_NUMBER,
        reference.element().begin(),
        reference.element().end(),
        List.of(new Replacement(reference.withTrimmedContent(), GT._T("Trim text"), true)));
  }
}
