package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.Innermost;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierSuggestions;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnElement;

final class IsbnLinkFinder {

  private static final char COLON = ':';
  private static final String BEFORE_ISBN_IN_LINK = " ,;.(";
  private static final String BETWEEN_REPEATED_ISBNS = ", ";
  private static final char PARENTHESIS_CLOSE = ')';
  private static final int LINK_TEXT_PREFIX_LENGTH = 7;
  private static final String LINK_TEXT_ELLIPSIS = "...]";
  private static final String LINK_END = "]";

  private final PageAnalysis analysis;
  private final String text;
  private final IsbnCorrections corrections;

  IsbnLinkFinder(final PageAnalysis analysis, final IsbnCorrections corrections) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.corrections = corrections;
  }

  Optional<CheckError> findSpecialPageLink(final IsbnElement isbn, final int algorithm) {
    if (isbn.isTemplateParameter()) {
      return Optional.empty();
    }
    final String isbnText = text.substring(isbn.begin(), isbn.end());
    return Innermost.find(analysis.getInternalLinks(), isbn.begin())
        .filter(link -> isbnText.equals(link.text()))
        .filter(this::isSpecialPage)
        .map(
            link ->
                new CheckError(
                    algorithm, link.begin(), link.end(), toReplacements(corrections.of(isbn))));
  }

  private boolean isSpecialPage(final InternalLinkElement link) {
    final String target =
        link.target().startsWith(String.valueOf(COLON))
            ? link.target().substring(1)
            : link.target();
    final int colon = target.indexOf(COLON);
    return colon > 0
        && analysis
            .getNamespace(CommonNamespaces.SPECIAL.id)
            .filter(namespace -> namespace.isPossibleName(target.substring(0, colon).trim()))
            .isPresent();
  }

  Optional<CheckError> findExternalLink(final IsbnElement isbn, final int algorithm) {
    if (isbn.isTemplateParameter()) {
      return Optional.empty();
    }
    return Innermost.find(analysis.getExternalLinks(), isbn.begin())
        .filter(link -> link.bracketed() && link.text() != null)
        .filter(link -> isbn.begin() >= textBegin(link))
        .map(link -> new CheckError(algorithm, link.begin(), link.end(), replacements(isbn, link)));
  }

  private static int textBegin(final ExternalLinkElement link) {
    final String linkText = link.text();
    return linkText == null ? link.end() : link.end() - 1 - linkText.length();
  }

  private List<Replacement> replacements(final IsbnElement isbn, final ExternalLinkElement link) {
    int begin = isbn.begin();
    while (begin > 0 && BEFORE_ISBN_IN_LINK.indexOf(text.charAt(begin - 1)) >= 0) {
      begin--;
    }
    final int realEnd = findRealEnd(isbn, link);
    int end = realEnd;
    while (end < link.end() && text.charAt(end) == PARENTHESIS_CLOSE) {
      end++;
    }
    final List<String> isbnCorrections = corrections.of(isbn);
    final String isbnText = text.substring(isbn.begin(), isbn.end());
    final List<Replacement> replacements = new ArrayList<>();
    if (begin > textBegin(link)) {
      replacements.addAll(movedReplacements(isbn, link, begin, realEnd, end, isbnCorrections));
    } else if (end >= link.end() - 1) {
      replacements.addAll(toReplacements(isbnCorrections));
      replacements.add(new Replacement(isbnText, false));
    }
    return IdentifierSuggestions.distinct(replacements);
  }

  private List<Replacement> movedReplacements(
      final IsbnElement isbn,
      final ExternalLinkElement link,
      final int begin,
      final int realEnd,
      final int end,
      final List<String> isbnCorrections) {
    final String isbnText = text.substring(isbn.begin(), isbn.end());
    final List<Replacement> replacements = new ArrayList<>();
    final String beforeIsbn = text.substring(begin, isbn.begin());
    final String labelPrefix =
        text.substring(link.begin(), link.begin() + LINK_TEXT_PREFIX_LENGTH)
            + LINK_TEXT_ELLIPSIS
            + beforeIsbn;
    final String movedPrefix =
        text.substring(link.begin(), begin) + text.substring(end, link.end()) + beforeIsbn;
    final String afterIsbn = text.substring(realEnd, end);
    for (final String correction : isbnCorrections) {
      replacements.add(
          new Replacement(
              movedPrefix + correction + afterIsbn, labelPrefix + correction + afterIsbn, false));
    }
    replacements.add(new Replacement(movedPrefix + isbnText, labelPrefix + isbnText, false));
    if (end < link.end()) {
      final String closedPrefix = text.substring(link.begin(), begin) + LINK_END + beforeIsbn;
      final String linkRest = text.substring(isbn.end(), link.end() - 1);
      for (final String correction : isbnCorrections) {
        replacements.add(
            new Replacement(
                closedPrefix + correction + linkRest, labelPrefix + correction + linkRest, false));
      }
      final String isbnAndRest = text.substring(isbn.begin(), link.end() - 1);
      replacements.add(
          new Replacement(closedPrefix + isbnAndRest, labelPrefix + isbnAndRest, false));
    }
    return replacements;
  }

  private int findRealEnd(final IsbnElement isbn, final ExternalLinkElement link) {
    int index = isbn.end();
    while (index < link.end() && BETWEEN_REPEATED_ISBNS.indexOf(text.charAt(index)) >= 0) {
      index++;
    }
    if (index < link.end() && !isbn.value().isEmpty() && text.startsWith(isbn.value(), index)) {
      return index + isbn.value().length();
    }
    return isbn.end();
  }

  static List<Replacement> toReplacements(final List<String> texts) {
    return texts.stream().map(replacement -> new Replacement(replacement, false)).toList();
  }
}
