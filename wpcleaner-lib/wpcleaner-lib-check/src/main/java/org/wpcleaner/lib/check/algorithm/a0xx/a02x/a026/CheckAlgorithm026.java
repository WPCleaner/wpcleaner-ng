package org.wpcleaner.lib.check.algorithm.a0xx.a02x.a026;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.tag.UnwantedFormattingTags;

@Component
public class CheckAlgorithm026 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 26;
  private static final UnwantedFormattingTags UNWANTED_TAGS =
      new UnwantedFormattingTags(ALGORITHM_NUMBER, HtmlTagType.B, "'''");

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return UNWANTED_TAGS.analyze(analysis);
  }
}
