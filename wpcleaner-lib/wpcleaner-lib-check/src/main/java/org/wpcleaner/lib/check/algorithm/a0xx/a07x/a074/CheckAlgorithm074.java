package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a074;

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
public class CheckAlgorithm074 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 74;
  private static final String LINK_START = "[[";
  private static final String LINK_END = "]]";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return analysis.getInternalLinks().stream()
        .filter(link -> link.target().isEmpty() && link.anchor() == null)
        .map(link -> new CheckError(ALGORITHM_NUMBER, link.begin(), link.end(), replacements(link)))
        .toList();
  }

  private static List<Replacement> replacements(final InternalLinkElement link) {
    final String text = link.text();
    if (text == null || text.isBlank()) {
      return List.of();
    }
    return List.of(
        new Replacement(LINK_START + text + LINK_END, false), new Replacement(text, false));
  }
}
