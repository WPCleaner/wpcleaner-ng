package org.wpcleaner.lib.check.algorithm.a1xx.a11x.a110;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.tag.UnwantedTags;

@Component
public class CheckAlgorithm110 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 110;
  private static final UnwantedTags UNWANTED_TAGS =
      new UnwantedTags(
          Set.of(WikiTagType.INCLUDEONLY, WikiTagType.NOINCLUDE, WikiTagType.ONLYINCLUDE));

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return UNWANTED_TAGS.findComplete(analysis).stream()
        .map(tag -> new CheckError(ALGORITHM_NUMBER, tag.begin(), tag.end(), List.of()))
        .toList();
  }
}
