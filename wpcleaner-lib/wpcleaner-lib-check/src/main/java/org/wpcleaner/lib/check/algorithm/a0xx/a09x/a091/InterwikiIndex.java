package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a091;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.net.URI;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.algorithm.link.ArticleUrl;

record InterwikiIndex(
    List<Interwiki> source,
    WikiDefinition wiki,
    boolean onlyLanguage,
    boolean onlyLocal,
    Map<String, List<Interwiki>> interwikisByHost) {

  InterwikiIndex {
    interwikisByHost = Map.copyOf(interwikisByHost);
  }

  static InterwikiIndex of(
      final List<Interwiki> source,
      final WikiDefinition wiki,
      final boolean onlyLanguage,
      final boolean onlyLocal) {
    return new InterwikiIndex(
        source,
        wiki,
        onlyLanguage,
        onlyLocal,
        source.stream()
            .filter(interwiki -> !onlyLanguage || interwiki.language() != null)
            .filter(interwiki -> !onlyLocal || interwiki.local())
            .filter(interwiki -> !ArticleUrl.isWikiItself(wiki, interwiki))
            .sorted(
                Comparator.comparing((Interwiki interwiki) -> interwiki.language() == null)
                    .thenComparing(interwiki -> interwiki.deprecated() != null))
            .flatMap(
                interwiki ->
                    ArticleUrl.findArticleHosts(interwiki).stream()
                        .map(host -> Map.entry(host, interwiki)))
            .collect(
                Collectors.groupingBy(
                    Map.Entry::getKey,
                    LinkedHashMap::new,
                    Collectors.mapping(Map.Entry::getValue, Collectors.toUnmodifiableList()))));
  }

  @SuppressWarnings({"ReferenceEquality", "PMD.CompareObjectsWithEquals"})
  boolean isBuiltFor(
      final List<Interwiki> otherSource,
      final WikiDefinition otherWiki,
      final boolean otherOnlyLanguage,
      final boolean otherOnlyLocal) {
    return source == otherSource
        && wiki.equals(otherWiki)
        && onlyLanguage == otherOnlyLanguage
        && onlyLocal == otherOnlyLocal;
  }

  List<Interwiki> findInterwikis(final URI uri) {
    return ArticleUrl.findArticleHost(uri)
        .map(host -> interwikisByHost.getOrDefault(host, List.of()))
        .orElse(List.of());
  }
}
