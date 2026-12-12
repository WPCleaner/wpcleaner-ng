package org.wpcleaner.lib.check.algorithm.identifier.issn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.Innermost;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextAreas;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTextSeparator;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierValues;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

final class IssnTextScanner {

  private static final String INCORRECT_PREFIX = "issn";
  private static final String PREFIX_FIRST_CHARACTERS = "Ii";
  private static final String ANCHOR_LINK = "[[ISSN#";
  private static final String INCORRECT_BEGIN_CHARACTERS = ":;‐\t—=–#";

  private final PageAnalysis analysis;
  private final String text;
  private final IdentifierTextAreas areas;
  private final List<IgnoredIdentifierTemplate> ignoredIncorrectTemplates;
  private final List<IssnElement> issns;

  IssnTextScanner(
      final PageAnalysis analysis,
      final List<IgnoredIdentifierTemplate> ignoredIncorrectTemplates,
      final List<IssnElement> templateIssns) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.areas = new IdentifierTextAreas(analysis);
    this.ignoredIncorrectTemplates = List.copyOf(ignoredIncorrectTemplates);
    this.issns = new ArrayList<>(templateIssns);
  }

  List<IssnElement> scan() {
    int index = 0;
    while (index < text.length() - 1) {
      index = scanAt(index);
    }
    return List.copyOf(issns);
  }

  private int scanAt(final int index) {
    final Optional<Integer> skippedEnd = areas.findSkippedEnd(index);
    if (skippedEnd.isPresent()) {
      return skippedEnd.get();
    }
    if (PREFIX_FIRST_CHARACTERS.indexOf(text.charAt(index)) < 0) {
      return index + 1;
    }
    return findPrefix(index).map(prefix -> scanPrefix(index, prefix)).orElse(index + 1);
  }

  private Optional<IssnPrefix> findPrefix(final int index) {
    if (text.startsWith(IssnElement.PREFIX, index)) {
      return Optional.of(new IssnPrefix(IssnElement.PREFIX, true));
    }
    final int prefixEnd = index + INCORRECT_PREFIX.length();
    if (text.regionMatches(true, index, INCORRECT_PREFIX, 0, INCORRECT_PREFIX.length())
        && (prefixEnd == text.length() || !Character.isDigit(text.charAt(prefixEnd)))) {
      return Optional.of(new IssnPrefix(INCORRECT_PREFIX, false));
    }
    return Optional.empty();
  }

  private int scanPrefix(final int prefixBegin, final IssnPrefix prefix) {
    if (issns.stream().anyMatch(issn -> issn.begin() <= prefixBegin && prefixBegin < issn.end())) {
      return prefixBegin + 1;
    }
    final Optional<Integer> nameEnd = areas.findSkippedNameEnd(prefixBegin);
    if (nameEnd.isPresent()) {
      return nameEnd.get();
    }
    final Optional<TemplateElement> template = Innermost.find(analysis.getTemplates(), prefixBegin);
    final Optional<IdentifierTemplateParameter> parameter =
        template.flatMap(templateElement -> findParameter(templateElement, prefixBegin));
    if (parameter.isPresent() && parameter.get().valueBegin(text) >= prefixBegin) {
      return prefixBegin + prefix.text().length();
    }
    final boolean valid =
        Innermost.find(analysis.getExternalLinks(), prefixBegin)
            .map(link -> isInLinkText(link, prefixBegin))
            .orElse(true);
    return scanNumber(
        new IssnCandidate(
            prefixBegin, prefix, valid, template.orElse(null), parameter.orElse(null)));
  }

  private static Optional<IdentifierTemplateParameter> findParameter(
      final TemplateElement template, final int index) {
    return IdentifierTemplateParameter.of(template).stream()
        .filter(
            candidate ->
                candidate.parameter().begin() <= index && index < candidate.parameter().end())
        .findFirst();
  }

  private static boolean isInLinkText(final ExternalLinkElement link, final int index) {
    final String linkText = link.text();
    return link.bracketed() && linkText != null && index >= link.end() - 1 - linkText.length();
  }

  private int scanNumber(final IssnCandidate candidate) {
    final int prefixBegin = candidate.prefixBegin();
    final int prefixEnd = prefixBegin + candidate.prefix().text().length();
    final int linkBegin = prefixBegin - IdentifierTextSeparator.INTERNAL_LINK_BEGIN.length();
    final boolean inInternalLink =
        linkBegin >= 0 && text.startsWith(IdentifierTextSeparator.INTERNAL_LINK_BEGIN, linkBegin);
    final int begin = inInternalLink ? linkBegin : prefixBegin;
    final int separatorBegin =
        inInternalLink && isInternalLinkEnd(prefixEnd)
            ? prefixEnd + IdentifierTextSeparator.INTERNAL_LINK_END.length()
            : prefixEnd;
    final IdentifierTextSeparator separator =
        IdentifierTextSeparator.scan(analysis, separatorBegin, INCORRECT_BEGIN_CHARACTERS);
    final IssnTextNumber number =
        IssnTextNumber.scan(
            text,
            separator.end(),
            candidate.prefix().correct() && separator.correct() && !inInternalLink);
    if (number.isEmpty()) {
      if (text.startsWith(candidate.prefix().text(), number.end())
          && !text.startsWith(ANCHOR_LINK, begin)) {
        issns.add(
            new IssnElement(begin, number.end(), "", "", candidate.valid(), false, false, null));
      }
      return number.end();
    }
    final int end = separator.extendEnd(text, begin, number.numberEnd());
    if (number.correct() || !isIgnoredIncorrect(candidate)) {
      issns.add(
          new IssnElement(
              begin,
              end,
              text.substring(number.numberBegin(), number.numberEnd()),
              IdentifierValues.cleanNumber(
                  analysis,
                  number.numberBegin(),
                  number.numberEnd(),
                  IssnElement.POSSIBLE_CHARACTERS),
              candidate.valid(),
              number.correct(),
              false,
              null));
    }
    return end;
  }

  private boolean isInternalLinkEnd(final int index) {
    return index + IdentifierTextSeparator.INTERNAL_LINK_END.length() < text.length()
        && text.startsWith(IdentifierTextSeparator.INTERNAL_LINK_END, index);
  }

  private boolean isIgnoredIncorrect(final IssnCandidate candidate) {
    final TemplateElement template = candidate.template();
    final IdentifierTemplateParameter parameter = candidate.parameter();
    return template != null
        && parameter != null
        && ignoredIncorrectTemplates.stream()
            .anyMatch(ignored -> ignored.ignoresParameter(template, parameter.name()));
  }

  private record IssnPrefix(String text, boolean correct) {}

  private record IssnCandidate(
      int prefixBegin,
      IssnPrefix prefix,
      boolean valid,
      @Nullable TemplateElement template,
      @Nullable IdentifierTemplateParameter parameter) {}
}
