package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.Innermost;

public final class IdentifierLinkFinder {

  private static final String BEFORE_IDENTIFIER_IN_LINK = " ,;.(";
  private static final String BETWEEN_REPEATED_IDENTIFIERS = ", ";
  private static final char PARENTHESIS_CLOSE = ')';
  private static final int LINK_TEXT_PREFIX_LENGTH = 7;
  private static final String LINK_TEXT_ELLIPSIS = "...]";
  private static final String LINK_END = "]";

  private final PageAnalysis analysis;
  private final String text;

  public IdentifierLinkFinder(final PageAnalysis analysis) {
    this.analysis = analysis;
    this.text = analysis.getText();
  }

  public Optional<CheckError> findExternalLink(
      final IdentifierElement identifier, final List<String> corrections, final int algorithm) {
    if (identifier.isTemplateParameter()) {
      return Optional.empty();
    }
    return Innermost.find(analysis.getExternalLinks(), identifier.begin())
        .filter(link -> link.bracketed() && link.text() != null)
        .filter(link -> identifier.begin() >= textBegin(link))
        .map(
            link ->
                new CheckError(
                    algorithm,
                    link.begin(),
                    link.end(),
                    replacements(identifier, link, corrections)));
  }

  public static List<Replacement> toReplacements(final List<String> texts) {
    return texts.stream().map(replacement -> new Replacement(replacement, false)).toList();
  }

  private static int textBegin(final ExternalLinkElement link) {
    final String linkText = link.text();
    return linkText == null ? link.end() : link.end() - 1 - linkText.length();
  }

  private List<Replacement> replacements(
      final IdentifierElement identifier,
      final ExternalLinkElement link,
      final List<String> corrections) {
    int begin = identifier.begin();
    while (begin > 0 && BEFORE_IDENTIFIER_IN_LINK.indexOf(text.charAt(begin - 1)) >= 0) {
      begin--;
    }
    final int realEnd = findRealEnd(identifier, link);
    int end = realEnd;
    while (end < link.end() && text.charAt(end) == PARENTHESIS_CLOSE) {
      end++;
    }
    final String identifierText = text.substring(identifier.begin(), identifier.end());
    final List<Replacement> replacements = new ArrayList<>();
    if (begin > textBegin(link)) {
      replacements.addAll(movedReplacements(identifier, link, begin, realEnd, end, corrections));
    } else if (end >= link.end() - 1) {
      replacements.addAll(toReplacements(corrections));
      replacements.add(new Replacement(identifierText, false));
    }
    return IdentifierSuggestions.distinct(replacements);
  }

  private List<Replacement> movedReplacements(
      final IdentifierElement identifier,
      final ExternalLinkElement link,
      final int begin,
      final int realEnd,
      final int end,
      final List<String> corrections) {
    final String identifierText = text.substring(identifier.begin(), identifier.end());
    final List<Replacement> replacements = new ArrayList<>();
    final String beforeIdentifier = text.substring(begin, identifier.begin());
    final String labelPrefix =
        text.substring(link.begin(), link.begin() + LINK_TEXT_PREFIX_LENGTH)
            + LINK_TEXT_ELLIPSIS
            + beforeIdentifier;
    final String movedPrefix =
        text.substring(link.begin(), begin) + text.substring(end, link.end()) + beforeIdentifier;
    final String afterIdentifier = text.substring(realEnd, end);
    for (final String correction : corrections) {
      replacements.add(
          new Replacement(
              movedPrefix + correction + afterIdentifier,
              labelPrefix + correction + afterIdentifier,
              false));
    }
    replacements.add(
        new Replacement(movedPrefix + identifierText, labelPrefix + identifierText, false));
    if (end < link.end()) {
      final String closedPrefix = text.substring(link.begin(), begin) + LINK_END + beforeIdentifier;
      final String linkRest = text.substring(identifier.end(), link.end() - 1);
      for (final String correction : corrections) {
        replacements.add(
            new Replacement(
                closedPrefix + correction + linkRest, labelPrefix + correction + linkRest, false));
      }
      final String identifierAndRest = text.substring(identifier.begin(), link.end() - 1);
      replacements.add(
          new Replacement(
              closedPrefix + identifierAndRest, labelPrefix + identifierAndRest, false));
    }
    return replacements;
  }

  private int findRealEnd(final IdentifierElement identifier, final ExternalLinkElement link) {
    int index = identifier.end();
    while (index < link.end() && BETWEEN_REPEATED_IDENTIFIERS.indexOf(text.charAt(index)) >= 0) {
      index++;
    }
    if (index < link.end()
        && !identifier.value().isEmpty()
        && text.startsWith(identifier.value(), index)) {
      return index + identifier.value().length();
    }
    return identifier.end();
  }
}
