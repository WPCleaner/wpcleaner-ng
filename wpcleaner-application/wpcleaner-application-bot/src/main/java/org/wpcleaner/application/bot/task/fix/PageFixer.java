package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckAlgorithmRegistry;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ErrorReplacement;
import org.wpcleaner.lib.check.formatting.AutomaticFormatter;

@Service
public class PageFixer {

  public static final int MAX_PASSES = 3;

  private final CheckAlgorithmRegistry algorithmRegistry;
  private final AutomaticFormatter automaticFormatter;

  public PageFixer(
      final CheckAlgorithmRegistry algorithmRegistry, final AutomaticFormatter automaticFormatter) {
    this.algorithmRegistry = algorithmRegistry;
    this.automaticFormatter = automaticFormatter;
  }

  public Optional<FixedPage> fix(final PageAnalysis original, final SelectedFixes fixes) {
    final List<CheckAlgorithm> activeAlgorithms = algorithmRegistry.getActiveAlgorithms(original);
    final List<CheckAlgorithm> algorithms = active(fixes.algorithms(), activeAlgorithms);
    final PageAnalysis mainFixed = applyAutomaticFixes(original, algorithms);
    if (mainFixed.getText().equals(original.getText())) {
      return Optional.empty();
    }
    final List<CheckAlgorithm> additionalAlgorithms =
        active(fixes.additionalAlgorithms(), activeAlgorithms);
    final PageAnalysis additionalFixed = applyAutomaticFixes(mainFixed, additionalAlgorithms);
    final PageAnalysis fixed = fixes.formatting() ? format(additionalFixed) : additionalFixed;
    final List<CheckAlgorithm> allAlgorithms =
        Stream.concat(algorithms.stream(), additionalAlgorithms.stream()).distinct().toList();
    final List<ErrorCounts> errorCounts =
        allAlgorithms.stream()
            .map(
                algorithm ->
                    new ErrorCounts(
                        algorithm, countErrors(original, algorithm), countErrors(fixed, algorithm)))
            .toList();
    return Optional.of(
        new FixedPage(
            fixed,
            errorCounts.stream().filter(ErrorCounts::isFixed).map(ErrorCounts::algorithm).toList(),
            errorCounts.stream()
                .filter(ErrorCounts::isFullyFixed)
                .map(ErrorCounts::algorithm)
                .toList()));
  }

  private static List<CheckAlgorithm> active(
      final List<CheckAlgorithm> algorithms, final List<CheckAlgorithm> activeAlgorithms) {
    return algorithms.stream().filter(activeAlgorithms::contains).toList();
  }

  private static PageAnalysis applyAutomaticFixes(
      final PageAnalysis analysis, final List<CheckAlgorithm> algorithms) {
    PageAnalysis current = analysis;
    for (int pass = 0; pass < MAX_PASSES; pass++) {
      final String text =
          ErrorReplacement.applyAll(current.getText(), replacements(current, algorithms));
      if (text.equals(current.getText())) {
        return current;
      }
      current = current.withText(text);
    }
    return current;
  }

  private static List<ErrorReplacement> replacements(
      final PageAnalysis analysis, final List<CheckAlgorithm> algorithms) {
    return algorithms.stream()
        .flatMap(algorithm -> algorithm.analyze(analysis).stream())
        .filter(CheckError::isError)
        .flatMap(
            error ->
                error.automaticReplacement().stream()
                    .map(replacement -> new ErrorReplacement(error, replacement.text())))
        .toList();
  }

  private PageAnalysis format(final PageAnalysis analysis) {
    final String text = automaticFormatter.tidyArticle(analysis);
    return text.equals(analysis.getText()) ? analysis : analysis.withText(text);
  }

  private static long countErrors(final PageAnalysis analysis, final CheckAlgorithm algorithm) {
    return algorithm.analyze(analysis).stream().filter(CheckError::isError).count();
  }

  private record ErrorCounts(CheckAlgorithm algorithm, long original, long remaining) {

    private boolean isFixed() {
      return remaining < original;
    }

    private boolean isFullyFixed() {
      return remaining == 0 && original > 0;
    }
  }
}
