package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;

final class SeveralDescriptions {

  private static final int MINIMUM_DESCRIPTIONS = 2;

  private final PageAnalysis analysis;
  private final ElementContainment containment;
  private final OptionSuggester suggester;
  private final int algorithm;

  SeveralDescriptions(final PageAnalysis analysis, final int algorithm) {
    this.analysis = analysis;
    this.containment = new ElementContainment(analysis);
    this.suggester = new OptionSuggester(analysis);
    this.algorithm = algorithm;
  }

  Stream<CheckError> errors(final ImageElement image, final ImageOptions options) {
    final List<ImageParameter> descriptions = options.descriptions();
    if (descriptions.size() < MINIMUM_DESCRIPTIONS) {
      return Stream.empty();
    }
    final ImageParameter kept = descriptions.getLast();
    if (kept.value().isBlank()) {
      return Stream.of(
          ImageParameterRanges.error(
              algorithm, kept, List.of(ImageParameterRanges.removal(false))));
    }
    final ContentSafety safety = ContentSafety.of(analysis, image, kept);
    final List<RelatedArea> keptArea =
        List.of(new RelatedArea(kept.begin(), kept.end(), GT._T("Description kept")));
    return IntStream.range(0, descriptions.size() - 1)
        .mapToObj(descriptions::get)
        .map(
            description ->
                new CheckError(
                    algorithm,
                    ImageParameterRanges.separatorBegin(description),
                    description.end(),
                    CheckErrorStatus.ERROR,
                    replacements(image, options, description, safety),
                    keptArea));
  }

  private List<Replacement> replacements(
      final ImageElement image,
      final ImageOptions options,
      final ImageParameter description,
      final ContentSafety safety) {
    if (description.value().isBlank()) {
      final boolean insideInnerElement =
          containment.isInTemplateOrParameterStartingAfter(description.begin(), image.begin());
      return List.of(ImageParameterRanges.removal(safety.safeEmpty() && !insideInnerElement));
    }
    if (isImageName(image, description)) {
      return List.of(ImageParameterRanges.removal(safety.safe()));
    }
    return suggester
        .suggest(description, options.all())
        .map(suggestion -> replacements(suggestion, safety))
        .orElse(List.of());
  }

  private static List<Replacement> replacements(
      final OptionSuggestion suggestion, final ContentSafety safety) {
    if (suggestion.isRemoval()) {
      return List.of(ImageParameterRanges.removal(safety.safe() && suggestion.automatic()));
    }
    final String target = suggestion.targetText();
    final boolean automatic =
        (safety.safe() || target.equalsIgnoreCase(suggestion.initialText()))
            && suggestion.automatic();
    return List.of(ImageParameterRanges.replacementOption(target, automatic));
  }

  private static boolean isImageName(final ImageElement image, final ImageParameter description) {
    final String value = description.value().strip();
    final String name = image.name();
    final int extensionIndex = name.lastIndexOf('.');
    return Stream.of(
            Optional.of(name),
            Optional.of(name)
                .filter(n -> extensionIndex > 0)
                .map(n -> n.substring(0, extensionIndex)))
        .flatMap(Optional::stream)
        .anyMatch(candidate -> isSameTitle(candidate, value));
  }

  private static boolean isSameTitle(final String first, final String second) {
    return first.replace('_', ' ').strip().equalsIgnoreCase(second.replace('_', ' ').strip());
  }
}
