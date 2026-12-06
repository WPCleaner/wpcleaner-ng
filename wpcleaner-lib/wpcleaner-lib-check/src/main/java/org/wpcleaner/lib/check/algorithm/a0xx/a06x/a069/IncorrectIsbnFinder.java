package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.api.repository.configuration.ConfigurationParser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierIgnoreRules;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierSuggestions;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnElement;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnSuggestions;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnValues;

final class IncorrectIsbnFinder {

  private static final int SPECIAL_VALUE_FIELDS = 3;

  private final PageAnalysis analysis;
  private final String text;
  private final IsbnCorrections corrections;
  private final IdentifierIgnoreRules ignoreRules;
  private final List<List<String>> specialValues;

  IncorrectIsbnFinder(
      final PageAnalysis analysis,
      final WPCleanerConfiguration configuration,
      final IsbnCorrections corrections) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.corrections = corrections;
    this.ignoreRules = new IdentifierIgnoreRules(analysis, configuration);
    this.specialValues =
        configuration.getLines(WPCleanerParameter.ISBN_SPECIAL_VALUES).stream()
            .map(ConfigurationParser::splitLine)
            .filter(fields -> fields.size() >= SPECIAL_VALUE_FIELDS)
            .toList();
  }

  Optional<CheckError> find(final IsbnElement isbn, final int algorithm) {
    if (isbn.correct() || !isbn.valid() || isIgnored(isbn)) {
      return Optional.empty();
    }
    final IsbnExtension extension = IsbnExtension.of(analysis, isbn.begin(), isbn.end());
    if (extension.surrounds(isbn.begin(), isbn.end())) {
      return Optional.of(createError(isbn, extension.begin(), extension.end(), algorithm));
    }
    return Optional.of(createError(isbn, isbn.begin(), isbn.end(), algorithm));
  }

  private CheckError createError(
      final IsbnElement isbn, final int begin, final int end, final int algorithm) {
    final String prefix = text.substring(begin, isbn.begin());
    final String suffix = text.substring(isbn.end(), end);
    final List<Replacement> replacements = new ArrayList<>(IsbnSuggestions.of(isbn));
    final String isbnText = text.substring(isbn.begin(), isbn.end());
    for (final String correction : corrections.of(isbn)) {
      if (!correction.equals(isbnText)) {
        if (!prefix.isEmpty()) {
          replacements.add(new Replacement(prefix + correction + suffix, false));
        }
        replacements.add(new Replacement(correction, false));
      }
    }
    return new CheckError(algorithm, begin, end, IdentifierSuggestions.distinct(replacements));
  }

  private boolean isIgnored(final IsbnElement isbn) {
    if (ignoreRules.isIgnored(isbn.begin(), isbn.template())) {
      return true;
    }
    final TemplateElement template = isbn.template();
    final Optional<TemplateParameter> parameter = IsbnValues.findParameter(isbn);
    return template != null
        && parameter.isPresent()
        && isSpecialValue(isbn, template, parameter.get());
  }

  private boolean isSpecialValue(
      final IsbnElement isbn, final TemplateElement template, final TemplateParameter parameter) {
    final String name = parameter.name();
    if (name == null || name.isBlank()) {
      return false;
    }
    return specialValues.stream()
        .anyMatch(
            fields ->
                analysis
                        .normalizeTitle(fields.getFirst(), CommonNamespaces.TEMPLATE.id)
                        .filter(template.title()::equals)
                        .isPresent()
                    && name.trim().equals(fields.get(1))
                    && isbn.value().equals(fields.get(2)));
  }
}
