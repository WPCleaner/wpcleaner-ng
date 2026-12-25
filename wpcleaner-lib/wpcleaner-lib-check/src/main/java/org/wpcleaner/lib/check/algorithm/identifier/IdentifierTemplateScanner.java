package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;

public final class IdentifierTemplateScanner<E> {

  private final String parameterName;
  private final List<IgnoredIdentifierTemplate> ignoredTemplates;
  private final ValueScanner<E> valueScanner;

  public IdentifierTemplateScanner(
      final String parameterName,
      final List<IgnoredIdentifierTemplate> ignoredTemplates,
      final ValueScanner<E> valueScanner) {
    this.parameterName = parameterName;
    this.ignoredTemplates = List.copyOf(ignoredTemplates);
    this.valueScanner = valueScanner;
  }

  List<E> scanIdentifierTemplate(final TemplateElement template, final String name) {
    return scan(template, name::equals, IdentifierTemplateKind.IDENTIFIER_TEMPLATE);
  }

  List<E> scanHelpNeededTemplate(final TemplateElement template, final String name) {
    return scan(template, name::equals, IdentifierTemplateKind.HELP_NEEDED_TEMPLATE);
  }

  List<E> scanIdentifierParameters(final TemplateElement template) {
    if (!hasIdentifierParameter(template)) {
      return List.of();
    }
    return scan(
        template, this::isIdentifierParameterName, IdentifierTemplateKind.IDENTIFIER_PARAMETER);
  }

  private boolean hasIdentifierParameter(final TemplateElement template) {
    for (final TemplateParameter parameter : template.parameters()) {
      final String name = parameter.name();
      if (name != null && isIdentifierParameterName(name)) {
        return true;
      }
    }
    return false;
  }

  private boolean isIdentifierParameterName(final String name) {
    if (!name.regionMatches(true, 0, parameterName, 0, parameterName.length())) {
      return false;
    }
    final String lowerCaseName = name.toLowerCase(Locale.ROOT);
    return lowerCaseName.startsWith(parameterName)
        && lowerCaseName.substring(parameterName.length()).chars().allMatch(Character::isDigit);
  }

  private List<E> scan(
      final TemplateElement template,
      final Predicate<String> nameMatcher,
      final IdentifierTemplateKind kind) {
    if (ignoredTemplates.stream().anyMatch(ignored -> ignored.ignoresTemplate(template))) {
      return List.of();
    }
    final List<E> identifiers = new ArrayList<>();
    for (final IdentifierTemplateParameter parameter : IdentifierTemplateParameter.of(template)) {
      if (nameMatcher.test(parameter.name())) {
        valueScanner.scan(template, parameter, kind).ifPresent(identifiers::add);
      }
    }
    return List.copyOf(identifiers);
  }

  @FunctionalInterface
  public interface ValueScanner<E> {

    Optional<E> scan(
        TemplateElement template,
        IdentifierTemplateParameter parameter,
        IdentifierTemplateKind kind);
  }
}
