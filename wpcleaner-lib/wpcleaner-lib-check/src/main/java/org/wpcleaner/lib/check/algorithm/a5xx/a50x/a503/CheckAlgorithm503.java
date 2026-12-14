package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a503;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm503 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 503;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return analysis.getInternalLinks().stream()
        .filter(link -> link.isInsideOne(analysis.getTitles()))
        .map(CheckAlgorithm503::createError)
        .toList();
  }

  private static CheckError createError(final InternalLinkElement link) {
    return new CheckError(
        ALGORITHM_NUMBER,
        link.begin(),
        link.end(),
        List.of(new Replacement(link.displayedText(), false)));
  }
}
