package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a520;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.NextCharacterFinder;

@Component
public class CheckAlgorithm520 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 520;
  private static final String WEIRD_CHARACTERS = "☃♙";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (!analysis.getPageTitle().isInMainNamespace()) {
      return List.of();
    }
    final String text = analysis.getText();
    final NextCharacterFinder weirdCharacters = new NextCharacterFinder(text, WEIRD_CHARACTERS);
    final List<CheckError> errors = new ArrayList<>();
    for (int index = weirdCharacters.next(0);
        index < text.length();
        index = weirdCharacters.next(index + 1)) {
      errors.add(createError(index));
    }
    return errors;
  }

  private static CheckError createError(final int index) {
    return new CheckError(ALGORITHM_NUMBER, index, index + 1, List.of(new Replacement("", false)));
  }
}
