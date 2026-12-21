package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.magiclink.MagicLinkElement;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.magiclink.MagicLinkType;

public record IdentifierMagicLinks(
    MagicLinkType type,
    String parameterName,
    WPCleanerParameter ignoreTemplates,
    List<String> templateLines) {

  public List<MagicLinkElement> outsideParameterValues(
      final PageAnalysis analysis, final WPCleanerConfiguration configuration) {
    final List<MagicLinkElement> magicLinks =
        analysis.getMagicLinks().stream().filter(link -> link.type() == type).toList();
    if (magicLinks.isEmpty()) {
      return List.of();
    }
    final IdentifierParameterValues parameterValues =
        new IdentifierParameterValues(
            analysis,
            parameterName,
            IgnoredIdentifierTemplate.of(analysis, configuration, ignoreTemplates),
            templateLines);
    return magicLinks.stream().filter(link -> !parameterValues.contains(link.begin())).toList();
  }
}
