package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.magiclink.MagicLinkElement;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.api.repository.magiclink.MagicLinkType;

public record IdentifierMagicLinks(
    MagicLinkType type,
    String parameterName,
    List<IgnoredIdentifierTemplate> ignoredTemplates,
    List<IdentifierTemplate> templates,
    List<IgnoredIdentifierTemplate> ignoredParameters) {

  public List<MagicLinkElement> outsideParameterValues(final PageAnalysis analysis) {
    final List<MagicLinkElement> magicLinks =
        analysis.getMagicLinks().stream()
            .filter(link -> link.type() == type)
            .filter(link -> !isInIgnoredParameter(analysis, link.begin()))
            .toList();
    if (magicLinks.isEmpty()) {
      return List.of();
    }
    final IdentifierParameterValues parameterValues =
        new IdentifierParameterValues(analysis, parameterName, ignoredTemplates, templates);
    return magicLinks.stream().filter(link -> !parameterValues.contains(link.begin())).toList();
  }

  private boolean isInIgnoredParameter(final PageAnalysis analysis, final int index) {
    return !ignoredParameters.isEmpty()
        && analysis.getTemplates().stream()
            .filter(template -> template.begin() < index && index < template.end())
            .anyMatch(template -> isInIgnoredParameter(template, index));
  }

  private boolean isInIgnoredParameter(final TemplateElement template, final int index) {
    return IdentifierTemplateParameter.of(template).stream()
        .filter(parameter -> isInValue(parameter.parameter(), index))
        .anyMatch(
            parameter ->
                ignoredParameters.stream()
                    .anyMatch(ignored -> ignored.ignoresParameter(template, parameter.name())));
  }

  private static boolean isInValue(final TemplateParameter parameter, final int index) {
    return parameter.end() - parameter.value().length() <= index && index < parameter.end();
  }
}
