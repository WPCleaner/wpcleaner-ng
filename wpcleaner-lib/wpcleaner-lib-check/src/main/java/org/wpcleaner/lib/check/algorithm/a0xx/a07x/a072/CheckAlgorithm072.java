package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a072;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnNumberAnalyzer;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnValues;

@Component
public class CheckAlgorithm072 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 72;

  private final IsbnNumberAnalyzer isbnNumberAnalyzer;

  public CheckAlgorithm072(final IsbnNumberAnalyzer isbnNumberAnalyzer) {
    this.isbnNumberAnalyzer = isbnNumberAnalyzer;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return isbnNumberAnalyzer.analyze(analysis, ALGORITHM_NUMBER, IsbnValues.ISBN_10_LENGTH);
  }
}
