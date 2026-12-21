package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm534 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 534;
  private static final String UPRIGHT_VALUE_PLACEHOLDER = "$1";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<String> uprightPrefixes = uprightPrefixes(analysis);
    final DuplicateOptions duplicates = new DuplicateOptions(analysis, ALGORITHM_NUMBER);
    final SeveralDescriptions descriptions = new SeveralDescriptions(analysis, ALGORITHM_NUMBER);
    final UprightValues uprightValues =
        new UprightValues(analysis, uprightPrefixes, ALGORITHM_NUMBER);
    return analysis.getImages().stream()
        .flatMap(
            image ->
                errors(
                    image,
                    ImageOptions.of(image, uprightPrefixes),
                    duplicates,
                    descriptions,
                    uprightValues))
        .sorted(Comparator.comparingInt(CheckError::begin).thenComparingInt(CheckError::end))
        .toList();
  }

  private static Stream<CheckError> errors(
      final ImageElement image,
      final ImageOptions options,
      final DuplicateOptions duplicates,
      final SeveralDescriptions descriptions,
      final UprightValues uprightValues) {
    return Stream.of(
            duplicates.errors(options),
            descriptions.errors(image, options),
            uprightValues.errors(image, options))
        .flatMap(errors -> errors);
  }

  private static List<String> uprightPrefixes(final PageAnalysis analysis) {
    return analysis
        .getMagicWord(ImageParameter.UPRIGHT)
        .map(
            magicWord ->
                magicWord.aliases().stream()
                    .filter(alias -> alias.endsWith(UPRIGHT_VALUE_PLACEHOLDER))
                    .map(
                        alias ->
                            alias.substring(0, alias.length() - UPRIGHT_VALUE_PLACEHOLDER.length()))
                    .toList())
        .orElse(List.of());
  }
}
