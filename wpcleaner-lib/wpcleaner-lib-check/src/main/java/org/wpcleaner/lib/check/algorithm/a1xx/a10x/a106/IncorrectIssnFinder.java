package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a106;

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
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierValues;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnElement;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnSuggestions;

final class IncorrectIssnFinder {

  private static final int SPECIAL_VALUE_FIELDS = 3;

  private final PageAnalysis analysis;
  private final String text;
  private final IssnCorrections corrections;
  private final IdentifierIgnoreRules ignoreRules;
  private final List<List<String>> specialValues;

  IncorrectIssnFinder(
      final PageAnalysis analysis,
      final WPCleanerConfiguration configuration,
      final IssnCorrections corrections) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.corrections = corrections;
    this.ignoreRules = new IdentifierIgnoreRules(analysis, configuration);
    this.specialValues =
        configuration.getLines(WPCleanerParameter.ISSN_SPECIAL_VALUES).stream()
            .map(ConfigurationParser::splitLine)
            .filter(fields -> fields.size() >= SPECIAL_VALUE_FIELDS)
            .toList();
  }

  Optional<CheckError> find(final IssnElement issn, final int algorithm) {
    if (issn.correct() || !issn.valid() || isIgnored(issn)) {
      return Optional.empty();
    }
    final String issnText = text.substring(issn.begin(), issn.end());
    final List<Replacement> replacements = new ArrayList<>(IssnSuggestions.of(issn));
    replacements.addAll(corrections.of(issn));
    return Optional.of(
        new CheckError(
            algorithm,
            issn.begin(),
            issn.end(),
            IdentifierSuggestions.distinct(
                replacements.stream()
                    .filter(replacement -> !replacement.text().equals(issnText))
                    .toList())));
  }

  private boolean isIgnored(final IssnElement issn) {
    final TemplateElement template = issn.template();
    return ignoreRules.isIgnored(issn.begin(), template)
        || (template != null
            && IdentifierValues.findParameter(template, issn.begin())
                .filter(parameter -> isSpecialValue(issn, template, parameter))
                .isPresent());
  }

  private boolean isSpecialValue(
      final IssnElement issn, final TemplateElement template, final TemplateParameter parameter) {
    final String name = parameter.name();
    return name != null
        && specialValues.stream()
            .anyMatch(
                fields ->
                    analysis
                            .normalizeTitle(fields.getFirst(), CommonNamespaces.TEMPLATE.id)
                            .filter(template.title()::equals)
                            .isPresent()
                        && name.trim().equals(fields.get(1))
                        && issn.value().equals(fields.get(2)));
  }
}
