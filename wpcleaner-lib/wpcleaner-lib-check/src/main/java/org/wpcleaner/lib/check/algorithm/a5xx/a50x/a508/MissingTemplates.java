package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a508;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Set;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.lib.check.PageData;

public record MissingTemplates(Set<PageTitle> titles) implements PageData {

  static final MissingTemplates UNKNOWN = new MissingTemplates(Set.of());

  private static final PageAnalysisCacheKey<MissingTemplates> STORED_MISSING_TEMPLATES =
      PageAnalysisCacheKey.keptForOtherTexts(_ -> UNKNOWN);

  public MissingTemplates {
    titles = Set.copyOf(titles);
  }

  public static MissingTemplates of(final PageAnalysis analysis) {
    return analysis.getCached(STORED_MISSING_TEMPLATES);
  }

  @Override
  public void storeIn(final PageAnalysis analysis) {
    analysis.store(STORED_MISSING_TEMPLATES, this);
  }

  public boolean contains(final PageTitle template) {
    return titles.contains(template);
  }
}
