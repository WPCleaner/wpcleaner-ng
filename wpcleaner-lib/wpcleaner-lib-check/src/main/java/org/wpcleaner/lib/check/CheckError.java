package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.Element;

public record CheckError(
    int algorithm,
    int begin,
    int end,
    CheckErrorStatus status,
    List<? extends Suggestion> suggestions,
    List<RelatedArea> relatedAreas)
    implements Element {

  public CheckError {
    suggestions = List.copyOf(suggestions);
    relatedAreas = List.copyOf(relatedAreas);
  }

  public CheckError(
      final int algorithm,
      final int begin,
      final int end,
      final List<? extends Suggestion> suggestions) {
    this(algorithm, begin, end, CheckErrorStatus.ERROR, suggestions, List.of());
  }

  public boolean isError() {
    return status == CheckErrorStatus.ERROR;
  }

  public List<Replacement> replacements() {
    return suggestions.stream()
        .filter(Replacement.class::isInstance)
        .map(Replacement.class::cast)
        .toList();
  }

  public Optional<Replacement> automaticReplacement() {
    return replacements().stream().filter(Replacement::automatic).findFirst();
  }
}
