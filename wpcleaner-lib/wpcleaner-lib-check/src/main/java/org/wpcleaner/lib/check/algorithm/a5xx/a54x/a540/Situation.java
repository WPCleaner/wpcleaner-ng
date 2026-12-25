package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a540;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;

final class Situation {

  private static final String APOSTROPHE = "'";
  private static final String ELLIPSIS = "...";
  private static final String QUOTES_INSIDE_ELEMENT = "''";
  private static final String NEW_LINE = "\n";
  private static final String TRAILING_PUNCTUATION = " .:;,";
  private static final char OPENING_PARENTHESIS = '(';
  private static final char CLOSING_PARENTHESIS = ')';

  private final PageAnalysis analysis;
  private final String text;
  private final UnclosedQuotes quotes;
  private final Scope scope;
  private final int contentBegin;
  private final int contentEnd;

  Situation(
      final PageAnalysis analysis,
      final Content content,
      final UnclosedQuotes quotes,
      final Scope scope) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.quotes = quotes;
    this.scope = scope;
    this.contentBegin = content.begin(scope.begin(), scope.end());
    this.contentEnd = content.end(quotes.end(), scope.end());
  }

  CheckError toError() {
    if (contentEnd <= quotes.end()) {
      return error(quotes.end(), new Replacement("", isSafeRemoval()));
    }
    return findFollowingElement()
        .map(this::closeAfter)
        .or(this::closeAtTheEnd)
        .orElseGet(
            () ->
                new CheckError(
                    CheckAlgorithm540.ALGORITHM_NUMBER, quotes.begin(), quotes.end(), List.of()));
  }

  private CheckError error(final int end, final Replacement replacement) {
    return new CheckError(
        CheckAlgorithm540.ALGORITHM_NUMBER, quotes.begin(), end, List.of(replacement));
  }

  private boolean isSafeRemoval() {
    return (!isAtBeginning() || scope.kind().emptiable())
        && scope.kind() != ScopeKind.UNNAMED_PARAMETER
        && !isAfterDigit()
        && isUnambiguous();
  }

  private boolean isAfterDigit() {
    return quotes.begin() > 0 && Character.isDigit(text.charAt(quotes.begin() - 1));
  }

  private boolean isAtBeginning() {
    return quotes.begin() <= contentBegin;
  }

  private boolean isUnambiguous() {
    return new ScopeText(analysis, scope, quotes).isUnambiguous();
  }

  private Optional<Element> findFollowingElement() {
    final int elementBegin = SkippedCharacters.WHITESPACE.forward(text, quotes.end());
    return Stream.of(
            analysis.getInternalLinks().stream(),
            analysis.getExternalLinks().stream(),
            analysis.getInterwikiLinks().stream(),
            analysis.getTemplates().stream())
        .<Element>flatMap(stream -> stream)
        .filter(element -> element.begin() == elementBegin && element.end() <= contentEnd)
        .filter(this::canBeQuoted)
        .findFirst();
  }

  private boolean canBeQuoted(final Element element) {
    final String elementText = text.substring(element.begin(), element.end());
    return !elementText.contains(NEW_LINE) && !elementText.contains(QUOTES_INSIDE_ELEMENT);
  }

  private CheckError closeAfter(final Element element) {
    final boolean automatic =
        !isTemplate(element)
            && scope.kind() != ScopeKind.UNNAMED_PARAMETER
            && (reachesTheEnd(element) || isBetweenParentheses(element))
            && isUnambiguous();
    return error(element.end(), closedAt(element.end(), automatic));
  }

  private boolean isTemplate(final Element element) {
    return analysis.getTemplates().stream()
        .anyMatch(template -> template.begin() == element.begin());
  }

  private boolean reachesTheEnd(final Element element) {
    return text.substring(element.end(), contentEnd)
        .chars()
        .allMatch(character -> TRAILING_PUNCTUATION.indexOf(character) >= 0);
  }

  private boolean isBetweenParentheses(final Element element) {
    return quotes.begin() > 0
        && text.charAt(quotes.begin() - 1) == OPENING_PARENTHESIS
        && element.end() < text.length()
        && text.charAt(element.end()) == CLOSING_PARENTHESIS;
  }

  private Optional<CheckError> closeAtTheEnd() {
    if (!isAtBeginning() || text.substring(0, contentEnd).endsWith(APOSTROPHE)) {
      return Optional.empty();
    }
    return Optional.of(error(contentEnd, closedAt(contentEnd, isSafeClosing())));
  }

  private boolean isSafeClosing() {
    final boolean suitableText =
        switch (scope.kind().closing()) {
          case ALWAYS -> true;
          case CLEAN_TEXT -> ClosableText.isClean(text.substring(quotes.end(), contentEnd));
          case NEVER -> false;
        };
    return suitableText && isUnambiguous();
  }

  private Replacement closedAt(final int end, final boolean automatic) {
    final String markup = text.substring(quotes.begin(), quotes.end());
    return new Replacement(
        text.substring(quotes.begin(), end) + markup, markup + ELLIPSIS + markup, automatic);
  }
}
