package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.analysis.PageAnalysisFactory;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class LinkedPagesExtractor {

  private final PageAnalysisFactory analysisFactory;

  public LinkedPagesExtractor(final PageAnalysisFactory analysisFactory) {
    this.analysisFactory = analysisFactory;
  }

  public List<PageTitle> extract(final WikiDefinition wiki, final String title, final String text) {
    return analysisFactory.analysis(wiki, title, text).getInternalLinks().stream()
        .map(InternalLinkElement::title)
        .filter(Objects::nonNull)
        .filter(linked -> linked.namespace() >= 0)
        .distinct()
        .toList();
  }
}
