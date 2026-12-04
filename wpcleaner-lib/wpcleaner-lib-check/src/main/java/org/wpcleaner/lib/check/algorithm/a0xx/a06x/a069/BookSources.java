package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

record BookSources(Set<String> namespaces, Set<String> pages) {

  private static final String SPECIAL = "Special";
  private static final String BOOK_SOURCES = "BookSources";
  private static final char COLON = ':';
  private static final char SLASH = '/';
  private static final char UNDERSCORE = '_';
  private static final char SPACE = ' ';
  private static final Map<String, BookSources> BY_LANGUAGE =
      Map.of(
          "cs",
          new BookSources(Set.of("Speciální"), Set.of(BOOK_SOURCES, "Zdroje knih", "KnižnéZdroje")),
          "de",
          new BookSources(Set.of("Spezial"), Set.of(BOOK_SOURCES, "ISBN Suche", "ISBN-Suche")),
          "en",
          new BookSources(Set.of(SPECIAL), Set.of(BOOK_SOURCES)),
          "es",
          new BookSources(Set.of("Especial"), Set.of(BOOK_SOURCES, "FuentesDeLibros")),
          "fr",
          new BookSources(
              Set.of("Spécial", "Sp%C3%A9cial"),
              Set.of(
                  BOOK_SOURCES,
                  "Ouvrages de référence",
                  "Ouvrages de reference",
                  "Ouvragesderéférence",
                  "Ouvragesdereference",
                  "Recherche ISBN",
                  "Recherche isbn",
                  "RechercheISBN",
                  "Rechercheisbn",
                  "Ouvrages de r%C3%A9f%C3%A9rence",
                  "Ouvrages%20de%20r%C3%A9f%C3%A9rence")),
          "it",
          new BookSources(Set.of("Speciale"), Set.of(BOOK_SOURCES, "RicercaISBN")),
          "nl",
          new BookSources(
              Set.of("Speciaal"), Set.of("Boekbronnen", "Boekinformatie", BOOK_SOURCES)),
          "ru",
          new BookSources(Set.of("Служебная"), Set.of(BOOK_SOURCES, "Источники книг")));

  static Optional<CheckError> findInternalLink(
      final InternalLinkElement link, final int algorithm) {
    final String target = link.target();
    final int colon = target.indexOf(COLON);
    if (colon < 0) {
      return Optional.empty();
    }
    final String namespace = target.substring(0, colon);
    final String page = target.substring(colon + 1);
    final int slash = page.indexOf(SLASH);
    final String pageBeforeSlash = slash > 0 ? page.substring(0, slash) : page;
    final boolean matches =
        BY_LANGUAGE.values().stream()
            .anyMatch(
                bookSources ->
                    containsTitle(bookSources.namespaces(), namespace)
                        && (containsTitle(bookSources.pages(), page)
                            || containsTitle(bookSources.pages(), pageBeforeSlash)));
    if (!matches) {
      return Optional.empty();
    }
    return Optional.of(
        new CheckError(
            algorithm,
            link.begin(),
            link.end(),
            List.of(new Replacement(link.displayedText(), false))));
  }

  private static boolean containsTitle(final Set<String> titles, final String title) {
    final String normalizedTitle = normalize(title);
    return titles.stream().map(BookSources::normalize).anyMatch(normalizedTitle::equals);
  }

  private static String normalize(final String title) {
    final String spacedTitle = title.replace(UNDERSCORE, SPACE).trim();
    return spacedTitle.isEmpty()
        ? spacedTitle
        : spacedTitle.substring(0, 1).toUpperCase(Locale.ROOT) + spacedTitle.substring(1);
  }

  static Optional<CheckError> findInterwikiLink(
      final InterwikiLinkElement link, final int algorithm) {
    final String target = link.target();
    final int colon = target.indexOf(COLON);
    if (colon <= 0) {
      return Optional.empty();
    }
    final String namespace = target.substring(0, colon);
    final Optional<BookSources> bookSources = Optional.ofNullable(BY_LANGUAGE.get(link.prefix()));
    if (!SPECIAL.equals(namespace)
        && bookSources.filter(sources -> sources.namespaces().contains(namespace)).isEmpty()) {
      return Optional.empty();
    }
    final String page = target.substring(colon + 1);
    final int slash = page.indexOf(SLASH);
    final String pageBeforeSlash =
        (slash > 0 ? page.substring(0, slash) : page).replace(UNDERSCORE, SPACE);
    if (!BOOK_SOURCES.equals(pageBeforeSlash)
        && bookSources.filter(sources -> sources.pages().contains(pageBeforeSlash)).isEmpty()) {
      return Optional.empty();
    }
    final String linkText = link.text();
    return Optional.of(
        new CheckError(
            algorithm,
            link.begin(),
            link.end(),
            linkText == null ? List.of() : List.of(new Replacement(linkText, false))));
  }
}
