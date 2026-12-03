package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a051;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.languagelink.LanguageLinkElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm051 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 51;
  private static final String LINK_START = "[[";
  private static final String INLINE_LINK_START = "[[:";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() % 2 != 0 || analysis.getTitles().isEmpty()) {
      return List.of();
    }
    final int lastTitleEnd = analysis.getTitles().getLast().end();
    return analysis.getLanguageLinks().stream()
        .filter(link -> link.begin() < lastTitleEnd)
        .map(link -> createError(analysis.getText(), link))
        .toList();
  }

  private static CheckError createError(final String text, final LanguageLinkElement link) {
    final String inlineLink =
        INLINE_LINK_START + text.substring(link.begin() + LINK_START.length(), link.end());
    return new CheckError(
        ALGORITHM_NUMBER, link.begin(), link.end(), List.of(new Replacement(inlineLink, false)));
  }
}
