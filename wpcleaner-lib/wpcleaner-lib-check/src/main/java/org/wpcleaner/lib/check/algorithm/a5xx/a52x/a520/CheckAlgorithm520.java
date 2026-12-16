package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a520;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm520 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 520;
  private static final Set<Character> WEIRD_CHARACTERS = Set.of('☃', '♙');

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() != CommonNamespaces.MAIN.id) {
      return List.of();
    }
    final String text = analysis.getText();
    return IntStream.range(0, text.length())
        .filter(index -> WEIRD_CHARACTERS.contains(text.charAt(index)))
        .mapToObj(CheckAlgorithm520::createError)
        .toList();
  }

  private static CheckError createError(final int index) {
    return new CheckError(ALGORITHM_NUMBER, index, index + 1, List.of(new Replacement("", false)));
  }
}
