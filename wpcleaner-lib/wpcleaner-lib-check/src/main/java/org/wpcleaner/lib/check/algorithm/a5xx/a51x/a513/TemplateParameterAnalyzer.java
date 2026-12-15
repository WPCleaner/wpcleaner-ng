package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;

final class TemplateParameterAnalyzer {

  private static final char LINK_END = ']';
  private static final String INTERNAL_LINK_START = "[[";
  private static final String TEMPLATE_START = "{{";

  private final PageAnalysis analysis;
  private final String text;
  private final PageConfiguration configuration;

  TemplateParameterAnalyzer(final PageAnalysis analysis, final PageConfiguration configuration) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.configuration = configuration;
  }

  List<CheckError> analyze(final TemplateElement template) {
    final List<TemplateTextParameter> textParameters =
        configuration.templateParameters().getOrDefault(template.title(), List.of());
    if (textParameters.isEmpty()) {
      return List.of();
    }
    final List<IdentifierTemplateParameter> parameters = IdentifierTemplateParameter.of(template);
    return textParameters.stream()
        .flatMap(
            textParameter ->
                parameters.stream()
                    .filter(parameter -> parameter.name().equals(textParameter.parameter()))
                    .findFirst()
                    .flatMap(parameter -> analyze(template, parameter.parameter(), textParameter))
                    .stream())
        .toList();
  }

  private Optional<CheckError> analyze(
      final TemplateElement template,
      final TemplateParameter parameter,
      final TemplateTextParameter textParameter) {
    final int valueBegin = parameter.end() - parameter.value().length();
    for (int index = valueBegin; index < parameter.end(); index++) {
      if (text.charAt(index) == LINK_END) {
        return Optional.empty();
      }
      final Optional<CheckError> error =
          analyzeElementAt(index, template, parameter, valueBegin, textParameter);
      if (error.isPresent()) {
        return error;
      }
    }
    return Optional.empty();
  }

  private Optional<CheckError> analyzeElementAt(
      final int index,
      final TemplateElement template,
      final TemplateParameter parameter,
      final int valueBegin,
      final TemplateTextParameter textParameter) {
    if (text.startsWith(INTERNAL_LINK_START, index)) {
      return analysis.getInternalLinks().stream()
          .filter(link -> link.begin() == index)
          .findFirst()
          .map(
              link ->
                  new CheckError(
                      CheckAlgorithm513.ALGORITHM_NUMBER,
                      valueBegin,
                      parameter.end(),
                      List.of(
                          new Replacement(
                              text.substring(valueBegin, link.begin())
                                  + link.displayedText()
                                  + text.substring(link.end(), parameter.end()),
                              textParameter.automatic() && isDirectlyIn(link, template)))));
    }
    if (text.startsWith(TEMPLATE_START, index)) {
      return analysis.getTemplates().stream()
          .filter(innerTemplate -> innerTemplate.begin() == index)
          .flatMap(innerTemplate -> configuration.findConfiguredTemplate(innerTemplate).stream())
          .findFirst()
          .map(
              configuredTemplate ->
                  new CheckError(
                      CheckAlgorithm513.ALGORITHM_NUMBER,
                      valueBegin,
                      parameter.end(),
                      replaceTemplate(configuredTemplate, parameter, valueBegin)));
    }
    return Optional.empty();
  }

  private List<Replacement> replaceTemplate(
      final ConfiguredTemplate configuredTemplate,
      final TemplateParameter parameter,
      final int valueBegin) {
    final TemplateElement innerTemplate = configuredTemplate.template();
    final TemplateReplacement templateReplacement = configuredTemplate.replacement();
    return templateReplacement
        .replaceFrom(text, innerTemplate, parameter.end())
        .map(
            replacementEnd ->
                new Replacement(
                    text.substring(valueBegin, innerTemplate.begin()) + replacementEnd,
                    templateReplacement.automatic()))
        .stream()
        .toList();
  }

  private boolean isDirectlyIn(final InternalLinkElement link, final TemplateElement template) {
    return analysis.getTemplates().stream()
        .filter(link::isInside)
        .max(Comparator.comparingInt(TemplateElement::begin))
        .filter(template::equals)
        .isPresent();
  }
}
