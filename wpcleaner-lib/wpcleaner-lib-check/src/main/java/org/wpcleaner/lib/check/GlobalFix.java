package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.function.Function;
import org.wpcleaner.api.analysis.PageAnalysis;

public record GlobalFix(String label, Function<PageAnalysis, String> fixedText) {

  public static GlobalFix firstReplacements(
      final String label, final Function<PageAnalysis, List<CheckError>> errors) {
    return new GlobalFix(
        label, analysis -> applyFirstReplacements(analysis, errors.apply(analysis)));
  }

  public static GlobalFix automaticReplacements(
      final String label, final Function<PageAnalysis, List<CheckError>> errors) {
    return new GlobalFix(
        label, analysis -> applyAutomaticReplacements(analysis, errors.apply(analysis)));
  }

  private static String applyAutomaticReplacements(
      final PageAnalysis analysis, final List<CheckError> errors) {
    return ErrorReplacement.applyAll(
        analysis.getText(),
        errors.stream()
            .filter(CheckError::isError)
            .flatMap(
                error ->
                    error.automaticReplacement().stream()
                        .map(replacement -> new ErrorReplacement(error, replacement.text())))
            .toList());
  }

  private static String applyFirstReplacements(
      final PageAnalysis analysis, final List<CheckError> errors) {
    return ErrorReplacement.applyAll(
        analysis.getText(),
        errors.stream()
            .filter(CheckError::isError)
            .filter(error -> !error.replacements().isEmpty())
            .map(error -> new ErrorReplacement(error, error.replacements().getFirst().text()))
            .toList());
  }
}
