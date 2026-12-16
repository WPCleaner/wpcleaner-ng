package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a516;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm516 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 516;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() != CommonNamespaces.MAIN.id) {
      return List.of();
    }
    return analysis.getTags().stream()
        .filter(tag -> tag.is(HtmlTagType.BR))
        .map(CheckAlgorithm516::toError)
        .toList();
  }

  private static CheckError toError(final TagElement tag) {
    return new CheckError(ALGORITHM_NUMBER, tag.begin(), tag.end(), List.of());
  }
}
