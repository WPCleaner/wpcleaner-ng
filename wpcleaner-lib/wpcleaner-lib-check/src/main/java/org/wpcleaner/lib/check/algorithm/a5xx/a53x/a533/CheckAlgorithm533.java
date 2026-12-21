package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a533;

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
public class CheckAlgorithm533 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 533;
  private static final String LINK_START = "[[";
  private static final char COLON = ':';
  private static final char SPACE = ' ';
  private static final String ESCAPED_COLON_PREFIX = ":";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return analysis.getInternalLinks().stream()
        .filter(link -> link.target().startsWith(ESCAPED_COLON_PREFIX))
        .map(link -> toError(analysis.getText(), link))
        .toList();
  }

  private static CheckError toError(final String text, final InternalLinkElement link) {
    return new CheckError(
        ALGORITHM_NUMBER,
        link.begin(),
        link.end(),
        List.of(new Replacement(withSingleColon(text, link), true)));
  }

  private static String withSingleColon(final String text, final InternalLinkElement link) {
    int index = link.begin() + LINK_START.length();
    while (index < link.end() && text.charAt(index) == SPACE) {
      index++;
    }
    while (index < link.end() && text.charAt(index) == COLON) {
      index++;
    }
    return LINK_START + COLON + text.substring(index, link.end());
  }
}
