package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.magiclink.MagicLinkElement;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.magiclink.MagicLinkType;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckError;

public record MagicLinkIdentifier(
    MagicLinkType type,
    String parameterName,
    String prefix,
    WPCleanerParameter ignoreTemplates,
    WPCleanerParameter templates,
    WPCleanerParameter interwikis) {

  public static final MagicLinkIdentifier PMID =
      new MagicLinkIdentifier(
          MagicLinkType.PMID,
          "pmid",
          "PMID",
          WPCleanerParameter.PMID_IGNORE_TEMPLATES,
          WPCleanerParameter.PMID_TEMPLATES,
          WPCleanerParameter.PMID_INTERWIKIS);

  public static final MagicLinkIdentifier RFC =
      new MagicLinkIdentifier(
          MagicLinkType.RFC,
          "rfc",
          "RFC",
          WPCleanerParameter.RFC_IGNORE_TEMPLATES,
          WPCleanerParameter.RFC_TEMPLATES,
          WPCleanerParameter.RFC_INTERWIKIS);

  public List<CheckError> suggestLinks(
      final int algorithmNumber,
      final PageAnalysis analysis,
      final WPCleanerConfiguration configuration,
      final SuggestedIdentifierTemplates suggestedIdentifierTemplates,
      final ConfiguredIdentifierTemplates configuredIdentifierTemplates) {
    final WikiDefinition wiki = analysis.getWiki();
    final List<MagicLinkElement> magicLinks =
        new IdentifierMagicLinks(
                type,
                parameterName,
                configuredIdentifierTemplates.ignoredTemplates(wiki, ignoreTemplates),
                configuredIdentifierTemplates.templates(wiki, templates),
                configuredIdentifierTemplates.magicLinksIgnoredParameters(wiki))
            .outsideParameterValues(analysis);
    if (magicLinks.isEmpty()) {
      return List.of();
    }
    final List<SuggestedIdentifierTemplate> suggestedTemplates =
        suggestedIdentifierTemplates.of(wiki, templates);
    final List<IdentifierInterwiki> suggestedInterwikis =
        IdentifierInterwiki.of(configuration, interwikis, prefix);
    return magicLinks.stream()
        .map(
            magicLink ->
                new CheckError(
                    algorithmNumber,
                    magicLink.begin(),
                    magicLink.end(),
                    IdentifierLinkFinder.toReplacements(
                        Stream.concat(
                                suggestedTemplates.stream()
                                    .map(template -> template.build(magicLink.number())),
                                suggestedInterwikis.stream()
                                    .map(interwiki -> interwiki.build(magicLink.number())))
                            .toList())))
        .toList();
  }
}
