package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a101;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm101 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 101;

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm101(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<CompleteTagElement> supTags =
        analysis.getCompleteTags().stream()
            .filter(tag -> tag.startTag().type().filter(HtmlTagType.SUP::equals).isPresent())
            .toList();
    if (supTags.isEmpty()) {
      return List.of();
    }
    final OrdinalSuffixes suffixes =
        OrdinalSuffixes.of(
            checkWikiRepository
                .getConfiguration(analysis.getWiki())
                .getAlgorithm(ALGORITHM_NUMBER)
                .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of())));
    return supTags.stream()
        .flatMap(tag -> findError(analysis.getText(), tag, suffixes).stream())
        .toList();
  }

  private static Optional<CheckError> findError(
      final String text, final CompleteTagElement supTag, final OrdinalSuffixes suffixes) {
    final int digitsBegin = findDigitsBegin(text, supTag.begin());
    if (digitsBegin == supTag.begin()) {
      return Optional.empty();
    }
    final String suffix = text.substring(supTag.startTag().end(), supTag.endTag().begin()).trim();
    if (!suffixes.isSuffix(suffix)) {
      return Optional.empty();
    }
    final String ordinal = text.substring(digitsBegin, supTag.begin()) + suffix;
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            digitsBegin,
            supTag.end(),
            Stream.concat(suffixes.findReplacement(ordinal).stream(), Stream.of(ordinal))
                .distinct()
                .map(replacement -> new Replacement(replacement, false))
                .toList()));
  }

  private static int findDigitsBegin(final String text, final int end) {
    int begin = end;
    while (begin > 0 && Character.isDigit(text.charAt(begin - 1))) {
      begin--;
    }
    return begin;
  }
}
