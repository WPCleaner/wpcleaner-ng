package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a540;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;

@Component
public class CheckAlgorithm540 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 540;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(GlobalFix.automaticReplacements(GT._T("Fix bold and italic"), this::analyze));
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<UnclosedQuotes> unclosedQuotes = UnclosedQuotes.list(analysis);
    if (unclosedQuotes.isEmpty()) {
      return List.of();
    }
    final Scopes scopes = Scopes.of(analysis);
    final Content content = Content.of(analysis);
    return unclosedQuotes.stream()
        .map(quotes -> new Situation(analysis, content, quotes, scopes.find(quotes)).toError())
        .toList();
  }
}
