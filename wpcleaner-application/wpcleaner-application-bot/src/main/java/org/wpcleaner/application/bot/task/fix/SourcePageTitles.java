package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.namespace.Namespace;

public final class SourcePageTitles {

  private final List<Namespace> namespaces;
  private final PageTitleNormalizer titleNormalizer;

  public SourcePageTitles(final List<Namespace> namespaces) {
    this.namespaces = List.copyOf(namespaces);
    this.titleNormalizer = new PageTitleNormalizer(namespaces);
  }

  public Optional<PageTitle> normalize(final String title, final int defaultNamespace) {
    return titleNormalizer.normalize(title, defaultNamespace);
  }

  public List<SourcePage> toSourcePages(final List<PageTitle> titles) {
    return titles.stream()
        .flatMap(
            title ->
                formatTitle(title).map(text -> new SourcePage(title.namespace(), text)).stream())
        .toList();
  }

  public Optional<String> formatTitle(final PageTitle title) {
    return Namespace.findNamespace(namespaces, title.namespace())
        .map(Namespace::name)
        .map(prefix -> prefix.isEmpty() ? title.text() : prefix + ":" + title.text());
  }
}
