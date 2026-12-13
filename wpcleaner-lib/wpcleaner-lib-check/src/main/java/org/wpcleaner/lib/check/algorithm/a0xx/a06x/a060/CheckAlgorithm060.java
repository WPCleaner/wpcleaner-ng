package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a060;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.TextExclusions;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;
import org.wpcleaner.lib.check.configuration.TemplateParameters;

@Component
public class CheckAlgorithm060 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 60;
  private static final String PARAMETER_IGNORE_PARAMETERS = "ignore_parameters";
  private static final String PARAMETER_IGNORE_TEMPLATES = "ignore_templates";
  private static final char OPENING_BRACKET = '[';
  private static final char CLOSING_BRACKET = ']';

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm060(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final TemplateParameters ignored =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()))
            .getTemplateParameters(PARAMETER_IGNORE_TEMPLATES, PARAMETER_IGNORE_PARAMETERS);
    final Set<PageTitle> ignoredTemplates =
        ignored.templates().stream()
            .flatMap(name -> normalizeTemplate(analysis, name).stream())
            .collect(Collectors.toSet());
    final Map<PageTitle, Set<String>> ignoredParameters = new HashMap<>();
    ignored
        .parameters()
        .forEach(
            (name, names) ->
                normalizeTemplate(analysis, name)
                    .ifPresent(title -> ignoredParameters.put(title, names)));
    final ParameterScanner scanner =
        new ParameterScanner(
            analysis.getText(),
            TextExclusions.of(analysis),
            analysis.getTemplates().stream()
                .collect(
                    Collectors.toUnmodifiableMap(
                        TemplateElement::begin, TemplateElement::end, Math::max)));
    final List<CheckError> errors = new ArrayList<>();
    analysis.getTemplates().stream()
        .filter(template -> !ignoredTemplates.contains(template.title()))
        .forEach(
            template ->
                errors.addAll(
                    analyzeTemplate(
                        template,
                        ignoredParameters.getOrDefault(template.title(), Set.of()),
                        scanner)));
    return errors.stream().sorted(Comparator.comparingInt(CheckError::begin)).toList();
  }

  private static Optional<PageTitle> normalizeTemplate(
      final PageAnalysis analysis, final String name) {
    return analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id);
  }

  private static List<CheckError> analyzeTemplate(
      final TemplateElement template,
      final Set<String> ignoredParameters,
      final ParameterScanner scanner) {
    final List<CheckError> errors = new ArrayList<>();
    int position = 0;
    for (final TemplateParameter parameter : template.parameters()) {
      final String parameterName = parameter.name();
      if (parameterName == null) {
        position++;
      }
      final String name = parameterName == null ? Integer.toString(position) : parameterName;
      if (!ignoredParameters.contains(name)) {
        scanner.findUnmatchedClosingBracket(parameter).ifPresent(errors::add);
      }
    }
    return errors;
  }

  private record ParameterScanner(
      String text, TextExclusions exclusions, Map<Integer, Integer> templateEnds) {
    Optional<CheckError> findUnmatchedClosingBracket(final TemplateParameter parameter) {
      int openingBrackets = 0;
      int index = parameter.end() - parameter.value().length();
      while (index < parameter.end()) {
        final char current = text.charAt(index);
        if (exclusions.contains(index)) {
          index++;
        } else if (templateEnds.containsKey(index)) {
          final int templateEnd = templateEnds.get(index);
          openingBrackets += countUnclosedOpeningBrackets(index, templateEnd);
          index = templateEnd;
        } else if (current == OPENING_BRACKET) {
          openingBrackets++;
          index++;
        } else if (current == CLOSING_BRACKET && openingBrackets > 0) {
          openingBrackets--;
          index++;
        } else if (current == CLOSING_BRACKET) {
          return Optional.of(createError(index, parameter.end()));
        } else {
          index++;
        }
      }
      return Optional.empty();
    }

    private int countUnclosedOpeningBrackets(final int begin, final int end) {
      int openingBrackets = 0;
      for (int index = begin; index < end; index++) {
        if (!exclusions.contains(index)) {
          final char current = text.charAt(index);
          if (current == OPENING_BRACKET) {
            openingBrackets++;
          } else if (current == CLOSING_BRACKET && openingBrackets > 0) {
            openingBrackets--;
          }
        }
      }
      return openingBrackets;
    }

    private CheckError createError(final int begin, final int parameterEnd) {
      int end = begin;
      while (end < parameterEnd && text.charAt(end) == CLOSING_BRACKET) {
        end++;
      }
      return new CheckError(ALGORITHM_NUMBER, begin, end, List.of(new Replacement("", false)));
    }
  }
}
