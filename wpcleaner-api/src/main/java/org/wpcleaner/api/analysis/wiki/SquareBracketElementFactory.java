package org.wpcleaner.api.analysis.wiki;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.category.CategoryElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.api.analysis.languagelink.LanguageLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.configuration.ConfigurationCache;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.Namespace;

final class SquareBracketElementFactory {

  private static final String LEADING_COLON = ":";
  private static final ConfigurationCache<Map<String, Interwiki>> INTERWIKIS_BY_LOWER_CASE_PREFIX =
      new ConfigurationCache<>();

  @Nullable private final Namespace categoryNamespace;
  private final Map<String, Interwiki> interwikisByLowerCasePrefix;
  @Nullable private final String mainPage;
  private final PageTitleNormalizer pageTitleNormalizer;
  private final List<CategoryElement> categories;
  private final List<InternalLinkElement> internalLinks;
  private final List<InterwikiLinkElement> interwikiLinks;
  private final List<LanguageLinkElement> languageLinks;

  SquareBracketElementFactory(
      final List<Interwiki> interwikis,
      @Nullable final String mainPage,
      final List<Namespace> namespaces,
      final PageTitleNormalizer pageTitleNormalizer) {
    this.categoryNamespace =
        Namespace.findNamespace(namespaces, CommonNamespaces.CATEGORY.id).orElse(null);
    this.interwikisByLowerCasePrefix =
        INTERWIKIS_BY_LOWER_CASE_PREFIX.get(
            List.of(interwikis), () -> mapInterwikisByLowerCasePrefix(interwikis));
    this.mainPage = mainPage;
    this.pageTitleNormalizer = pageTitleNormalizer;
    this.categories = new ArrayList<>();
    this.internalLinks = new ArrayList<>();
    this.interwikiLinks = new ArrayList<>();
    this.languageLinks = new ArrayList<>();
  }

  private static Map<String, Interwiki> mapInterwikisByLowerCasePrefix(
      final List<Interwiki> interwikis) {
    final Map<String, Interwiki> interwikisByPrefix = new HashMap<>();
    interwikis.forEach(
        interwiki ->
            interwikisByPrefix.putIfAbsent(interwiki.prefix().toLowerCase(Locale.ROOT), interwiki));
    return Map.copyOf(interwikisByPrefix);
  }

  private Optional<Interwiki> findInterwiki(final String prefix) {
    return Optional.ofNullable(interwikisByLowerCasePrefix.get(prefix.toLowerCase(Locale.ROOT)));
  }

  List<CategoryElement> getCategories() {
    return categories;
  }

  List<InternalLinkElement> getInternalLinks() {
    return internalLinks;
  }

  List<InterwikiLinkElement> getInterwikiLinks() {
    return interwikiLinks;
  }

  List<LanguageLinkElement> getLanguageLinks() {
    return languageLinks;
  }

  void persist(final int begin, final int end, final String target, @Nullable final String value) {
    final String targetWithoutLeadingSpaces = target.stripLeading();
    final boolean leadingColon = targetWithoutLeadingSpaces.startsWith(LEADING_COLON);
    final String linkTarget =
        leadingColon ? targetWithoutLeadingSpaces.substring(LEADING_COLON.length()) : target;
    final LinkParts linkParts = new LinkParts(begin, end, value, leadingColon);
    persistTarget(linkParts, linkTarget, linkTarget, leadingColon);
  }

  private void persistTarget(
      final LinkParts linkParts,
      final String linkTarget,
      final String titleTarget,
      final boolean escaped) {
    final int column = titleTarget.indexOf(':');
    if (column <= 0) {
      persistInternalLink(linkParts, linkTarget, titleTarget);
      return;
    }
    final String beforeColumn =
        PageTitleNormalizer.normalizeSpaces(titleTarget.substring(0, column));
    final String afterColumn = titleTarget.substring(column + 1);
    final Optional<Interwiki> interwikiOpt = findInterwiki(beforeColumn);
    if (interwikiOpt.isPresent()) {
      final Interwiki interwiki = interwikiOpt.get();
      if (interwiki.localInterwiki()) {
        persistTarget(linkParts, linkTarget, localTitle(afterColumn), true);
      } else if (interwiki.language() != null && !escaped) {
        languageLinks.add(
            new LanguageLinkElement(
                linkParts.begin(),
                linkParts.end(),
                interwiki.prefix(),
                afterColumn.trim(),
                linkParts.text()));
      } else {
        persistInterwikiLink(linkParts, interwiki.prefix(), afterColumn);
      }
    } else if (!escaped
        && categoryNamespace != null
        && categoryNamespace.isPossibleName(beforeColumn)) {
      categories.add(
          new CategoryElement(
              linkParts.begin(),
              linkParts.end(),
              beforeColumn,
              afterColumn.trim(),
              pageTitleNormalizer.normalize(titleTarget, CommonNamespaces.MAIN.id).orElse(null),
              linkParts.text()));
    } else {
      persistInternalLink(linkParts, linkTarget, titleTarget);
    }
  }

  Element persistRedirectLink(
      final int begin, final int end, final String target, @Nullable final String value) {
    final String targetWithoutLeadingSpaces = target.stripLeading();
    final boolean leadingColon = targetWithoutLeadingSpaces.startsWith(LEADING_COLON);
    final String linkTarget =
        leadingColon ? targetWithoutLeadingSpaces.substring(LEADING_COLON.length()) : target;
    final LinkParts linkParts = new LinkParts(begin, end, value, leadingColon);
    return persistRedirectTarget(linkParts, linkTarget, linkTarget);
  }

  private Element persistRedirectTarget(
      final LinkParts linkParts, final String linkTarget, final String titleTarget) {
    final int column = titleTarget.indexOf(':');
    if (column <= 0) {
      return persistInternalLink(linkParts, linkTarget, titleTarget);
    }
    final String beforeColumn =
        PageTitleNormalizer.normalizeSpaces(titleTarget.substring(0, column));
    final Optional<Interwiki> interwiki = findInterwiki(beforeColumn);
    if (interwiki.isEmpty()) {
      return persistInternalLink(linkParts, linkTarget, titleTarget);
    }
    final String afterColumn = titleTarget.substring(column + 1);
    if (interwiki.get().localInterwiki()) {
      return persistRedirectTarget(linkParts, linkTarget, localTitle(afterColumn));
    }
    return persistInterwikiLink(linkParts, interwiki.get().prefix(), afterColumn);
  }

  private String localTitle(final String afterColumn) {
    return mainPage != null && afterColumn.isBlank() ? mainPage : afterColumn;
  }

  private InterwikiLinkElement persistInterwikiLink(
      final LinkParts linkParts, final String prefix, final String target) {
    final AnchoredTarget anchoredTarget = AnchoredTarget.split(target);
    final InterwikiLinkElement interwikiLink =
        new InterwikiLinkElement(
            linkParts.begin(),
            linkParts.end(),
            prefix,
            anchoredTarget.target(),
            anchoredTarget.anchor(),
            linkParts.text(),
            linkParts.leadingColon());
    interwikiLinks.add(interwikiLink);
    return interwikiLink;
  }

  private InternalLinkElement persistInternalLink(
      final LinkParts linkParts, final String target, final String titleTarget) {
    final AnchoredTarget anchoredTarget = AnchoredTarget.split(target);
    final InternalLinkElement internalLink =
        new InternalLinkElement(
            linkParts.begin(),
            linkParts.end(),
            anchoredTarget.target(),
            pageTitleNormalizer.normalize(titleTarget, CommonNamespaces.MAIN.id).orElse(null),
            anchoredTarget.anchor(),
            linkParts.text(),
            linkParts.leadingColon());
    internalLinks.add(internalLink);
    return internalLink;
  }

  private record LinkParts(int begin, int end, @Nullable String text, boolean leadingColon) {}

  private record AnchoredTarget(String target, @Nullable String anchor) {

    private static final char ANCHOR = '#';
    private static final Pattern NUMERIC_CHARACTER_REFERENCE =
        Pattern.compile("&#(\\d+|[xX][0-9a-fA-F]+);");

    static AnchoredTarget split(final String fullTarget) {
      final int anchorIndex = findAnchor(fullTarget);
      if (anchorIndex < 0) {
        return new AnchoredTarget(fullTarget.trim(), null);
      }
      return new AnchoredTarget(
          fullTarget.substring(0, anchorIndex).trim(),
          fullTarget.substring(anchorIndex + 1).trim());
    }

    private static int findAnchor(final String fullTarget) {
      final Matcher matcher = NUMERIC_CHARACTER_REFERENCE.matcher(fullTarget);
      int anchorIndex = fullTarget.indexOf(ANCHOR);
      while (anchorIndex > 0
          && matcher.find(anchorIndex - 1)
          && matcher.start() == anchorIndex - 1) {
        anchorIndex = fullTarget.indexOf(ANCHOR, matcher.end());
      }
      return anchorIndex;
    }
  }
}
