package org.wpcleaner.lib.check.algorithm.link;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

public record IgnoredLinks(Set<IgnoredLink> links) {

  private static final String PARAMETER_IGNORE_LINKS = "ignore_links";
  private static final char ANCHOR = '#';

  public IgnoredLinks {
    links = Set.copyOf(links);
  }

  public static IgnoredLinks of(
      final CheckAlgorithmConfiguration configuration, final PageTitleNormalizer titleNormalizer) {
    return new IgnoredLinks(
        configuration.getStrings(PARAMETER_IGNORE_LINKS).stream()
            .flatMap(
                name ->
                    titleNormalizer.normalize(name, CommonNamespaces.MAIN.id).stream()
                        .map(title -> new IgnoredLink(title, anchorOf(name))))
            .collect(Collectors.toSet()));
  }

  @Nullable
  private static String anchorOf(final String name) {
    final int anchor = name.indexOf(ANCHOR);
    return anchor < 0 ? null : name.substring(anchor + 1).strip();
  }

  public boolean contains(final InternalLinkElement link) {
    final PageTitle title = link.title();
    return title != null
        && links.stream()
            .anyMatch(
                ignored ->
                    ignored.title().equals(title)
                        && (ignored.anchor() == null
                            || Objects.equals(ignored.anchor(), link.anchor())));
  }

  public record IgnoredLink(PageTitle title, @Nullable String anchor) {}
}
