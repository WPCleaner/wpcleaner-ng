package org.wpcleaner.lib.check.algorithm.link;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.repository.namespace.Namespace;

public final class TitleViews {

  private TitleViews() {}

  public static String url(final PageAnalysis analysis, final PageTitle title) {
    final String prefix =
        analysis
            .getNamespace(title.namespace())
            .map(Namespace::canonical)
            .map(namespace -> namespace + ":")
            .orElse("");
    return analysis.getWiki().pageUrl(prefix + title.text());
  }
}
