package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;

record InnerElement(
    int begin, int end, @Nullable String displayedText, boolean first, boolean last, boolean full) {

  static InnerElement of(
      final InternalLinkElement link, final String url, final PageConfiguration configuration) {
    final Optional<PageTitle> title = Optional.ofNullable(link.title());
    return new InnerElement(
        link.begin(),
        link.end(),
        link.displayedText(),
        title.filter(configuration.linksFirst()::contains).isPresent(),
        title.filter(configuration.linksLast()::contains).isPresent(),
        configuration.isFull(link.title(), url));
  }

  static InnerElement of(final TemplateElement template) {
    return new InnerElement(template.begin(), template.end(), null, false, false, false);
  }
}
