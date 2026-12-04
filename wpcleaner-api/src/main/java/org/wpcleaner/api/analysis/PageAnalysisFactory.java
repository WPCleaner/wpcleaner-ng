package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Service;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class PageAnalysisFactory {

  private final PageAnalysisRepositories repositories;

  public PageAnalysisFactory(final PageAnalysisRepositories repositories) {
    this.repositories = repositories;
  }

  public PageAnalysis analysis(final WikiDefinition wiki, final String title, final String text) {
    return new PageAnalysis(wiki, title, text, repositories);
  }
}
