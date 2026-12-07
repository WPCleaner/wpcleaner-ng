package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a066;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.tag.SmallCaption;

@Component
public class CheckAlgorithm066 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 66;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    return SmallCaption.find(analysis).stream()
        .filter(SmallCaption::isFullySmall)
        .map(caption -> caption.toError(ALGORITHM_NUMBER, text))
        .toList();
  }
}
