package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a503;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.title.TitleElement;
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
    final List<TitleElement> titles = analysis.getTitles();
    return analysis.getInternalLinks().stream()
        .filter(link -> isInsideTitle(link, titles))
        .map(CheckAlgorithm503::createError)
        .toList();
  }

  private static boolean isInsideTitle(
      final InternalLinkElement link, final List<TitleElement> titles) {
    int low = 0;
    int high = titles.size();
    while (low < high) {
      final int middle = (low + high) >>> 1;
      if (titles.get(middle).begin() <= link.begin()) {
        low = middle + 1;
      } else {
        high = middle;
      }
    }
    return low > 0 && link.isInside(titles.get(low - 1));
  }

  private static CheckError createError(final InternalLinkElement link) {
    return new CheckError(
        ALGORITHM_NUMBER,
        link.begin(),
        link.end(),
        List.of(new Replacement(link.displayedText(), false)));
  }
}
