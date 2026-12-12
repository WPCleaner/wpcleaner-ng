package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a102;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;
import org.wpcleaner.lib.check.algorithm.identifier.IgnoredIdentifierTemplate;

final class PmidTemplateScanner {

  private static final String PMID_PARAMETER = "pmid";
  private static final String TRAILING_SPACES = " \n";

  private final PageAnalysis analysis;
  private final String text;
  private final List<IgnoredIdentifierTemplate> ignoredTemplates;

  PmidTemplateScanner(
      final PageAnalysis analysis, final List<IgnoredIdentifierTemplate> ignoredTemplates) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.ignoredTemplates = List.copyOf(ignoredTemplates);
  }

  List<PmidElement> scanPmidTemplate(final TemplateElement template, final String name) {
    return scan(template, name::equals, false);
  }

  List<PmidElement> scanPmidParameters(final TemplateElement template) {
    return scan(template, PmidTemplateScanner::isPmidParameterName, true);
  }

  private static boolean isPmidParameterName(final String name) {
    final String lowerCaseName = name.toLowerCase(Locale.ROOT);
    return lowerCaseName.startsWith(PMID_PARAMETER)
        && lowerCaseName.substring(PMID_PARAMETER.length()).chars().allMatch(Character::isDigit);
  }

  private List<PmidElement> scan(
      final TemplateElement template,
      final Predicate<String> nameMatcher,
      final boolean acceptAllValues) {
    if (ignoredTemplates.stream().anyMatch(ignored -> ignored.ignoresTemplate(template))) {
      return List.of();
    }
    final List<PmidElement> pmids = new ArrayList<>();
    for (final IdentifierTemplateParameter parameter : IdentifierTemplateParameter.of(template)) {
      if (nameMatcher.test(parameter.name()) && !parameter.parameter().value().isBlank()) {
        scanValue(template, parameter, acceptAllValues).ifPresent(pmids::add);
      }
    }
    return List.copyOf(pmids);
  }

  private Optional<PmidElement> scanValue(
      final TemplateElement template,
      final IdentifierTemplateParameter parameter,
      final boolean acceptAllValues) {
    final int valueBegin = parameter.valueBegin(text);
    final int valueEnd = valueBegin + parameter.parameter().value().trim().length();
    final ValueScan scan = new ValueScan();
    int index = valueBegin;
    while (scan.ok && index < valueEnd) {
      index = scan.scanAt(index);
    }
    if (scan.ok && scan.numberBegin >= 0) {
      return Optional.of(
          new PmidElement(
              scan.numberBegin,
              scan.numberEnd,
              text.substring(scan.numberBegin, scan.numberEnd),
              true,
              scan.correct,
              template));
    }
    if (!acceptAllValues) {
      return Optional.empty();
    }
    return Optional.of(
        new PmidElement(
            valueBegin, valueEnd, text.substring(valueBegin, valueEnd), true, false, template));
  }

  private final class ValueScan {

    private boolean ok = true;
    private boolean correct = true;
    private boolean spaceAfterNumber;
    private int numberBegin = -1;
    private int numberEnd = -1;

    private int scanAt(final int index) {
      final char character = text.charAt(index);
      if (PmidElement.isDigit(character)) {
        if (numberBegin < 0) {
          numberBegin = index;
        }
        correct &= !spaceAfterNumber;
        numberEnd = index + 1;
        return index + 1;
      }
      if (numberBegin >= 0 && TRAILING_SPACES.indexOf(character) >= 0) {
        spaceAfterNumber = true;
        return index + 1;
      }
      if (PmidElement.INCORRECT_CHARACTERS.indexOf(character) >= 0) {
        correct = false;
        return index + 1;
      }
      final Optional<Integer> commentEnd =
          analysis.getComments().stream()
              .filter(comment -> comment.begin() == index)
              .map(Element::end)
              .findFirst();
      if (commentEnd.isPresent()) {
        return commentEnd.get();
      }
      ok = false;
      return index;
    }
  }
}
