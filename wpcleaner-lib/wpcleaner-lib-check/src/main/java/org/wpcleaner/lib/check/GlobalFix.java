package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import org.wpcleaner.api.analysis.PageAnalysis;

public record GlobalFix(String label, Function<PageAnalysis, String> fixedText) {

  public static GlobalFix firstReplacements(
      final String label, final Function<PageAnalysis, List<CheckError>> errors) {
    return new GlobalFix(
        label, analysis -> applyFirstReplacements(analysis, errors.apply(analysis)));
  }

  private static String applyFirstReplacements(
      final PageAnalysis analysis, final List<CheckError> errors) {
    final StringBuilder text = new StringBuilder(analysis.getText());
    int limit = text.length();
    for (final CheckError error :
        errors.stream().sorted(Comparator.comparingInt(CheckError::begin).reversed()).toList()) {
      if (error.end() <= limit && !error.replacements().isEmpty()) {
        text.replace(error.begin(), error.end(), error.replacements().getFirst().text());
        limit = error.begin();
      }
    }
    return text.toString();
  }
}
