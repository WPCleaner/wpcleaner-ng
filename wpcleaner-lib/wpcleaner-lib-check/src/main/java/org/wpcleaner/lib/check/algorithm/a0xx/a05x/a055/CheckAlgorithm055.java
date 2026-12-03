package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a055;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm055 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 55;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() % 2 != 0) {
      return List.of();
    }
    final List<TagElement> smallTags =
        analysis.getTags().stream()
            .filter(tag -> tag.type().filter(HtmlTagType.SMALL::equals).isPresent())
            .toList();
    if (smallTags.isEmpty()) {
      return List.of();
    }
    return new NestedSmallTags(analysis, smallTags).analyze();
  }
}
