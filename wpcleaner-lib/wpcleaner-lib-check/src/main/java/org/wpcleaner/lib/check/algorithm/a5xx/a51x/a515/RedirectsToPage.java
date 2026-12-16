package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a515;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Set;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.lib.check.PageData;

public record RedirectsToPage(Set<PageTitle> titles) implements PageData {

  static final RedirectsToPage UNKNOWN = new RedirectsToPage(Set.of());

  private static final PageAnalysisCacheKey<RedirectsToPage> STORED_REDIRECTS_TO_PAGE =
      PageAnalysisCacheKey.keptForOtherTexts(_ -> UNKNOWN);

  public RedirectsToPage {
    titles = Set.copyOf(titles);
  }

  public static RedirectsToPage of(final PageAnalysis analysis) {
    return analysis.getCached(STORED_REDIRECTS_TO_PAGE);
  }

  @Override
  public void storeIn(final PageAnalysis analysis) {
    analysis.store(STORED_REDIRECTS_TO_PAGE, this);
  }

  public boolean contains(final PageTitle title) {
    return titles.contains(title);
  }
}
