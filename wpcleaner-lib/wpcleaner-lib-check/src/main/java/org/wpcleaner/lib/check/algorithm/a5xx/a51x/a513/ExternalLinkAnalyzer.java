package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a513;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;

final class ExternalLinkAnalyzer {

  private static final String INTERNAL_LINK_START = "[[";
  private static final String TEMPLATE_START = "{{";
  private static final String PUNCTUATION_AFTER_TEMPLATE = ",.;:!?()\"-–—";
  private static final String SEPARATORS_BEFORE_TEMPLATE = "(,";
  private static final String TRUNCATED_LINK_START = "[...";
  private static final String TRUNCATED_LINK = "[....]";
  private static final String LINK_END = "]";
  private static final String SPACE = " ";

  private final PageAnalysis analysis;
  private final String text;
  private final PageConfiguration configuration;
  private final ExtraTextFinder extraTextFinder;

  ExternalLinkAnalyzer(final PageAnalysis analysis, final PageConfiguration configuration) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.configuration = configuration;
    this.extraTextFinder = new ExtraTextFinder(text, configuration);
  }

  Optional<CheckError> analyze(final ExternalLinkElement link) {
    final String linkText = link.text();
    if (linkText == null) {
      return Optional.empty();
    }
    final LinkPositions positions = LinkPositions.of(text, link, linkText);
    if (linkText.contains(INTERNAL_LINK_START)) {
      final Optional<CheckError> error =
          analysis.getInternalLinks().stream()
              .filter(internalLink -> internalLink.begin() >= positions.textBegin())
              .filter(internalLink -> internalLink.end() <= positions.closeBracket())
              .findFirst()
              .map(
                  internalLink ->
                      createError(
                          positions, InnerElement.of(internalLink, link.target(), configuration)));
      if (error.isPresent()) {
        return error;
      }
    }
    if (!linkText.contains(TEMPLATE_START) || configuration.templates().isEmpty()) {
      return Optional.empty();
    }
    return analysis.getTemplates().stream()
        .filter(template -> template.begin() >= positions.textBegin())
        .filter(template -> template.end() <= positions.closeBracket())
        .flatMap(template -> configuration.findConfiguredTemplate(template).stream())
        .findFirst()
        .map(configuredTemplate -> analyzeTemplate(positions, configuredTemplate));
  }

  private CheckError analyzeTemplate(
      final LinkPositions positions, final ConfiguredTemplate configuredTemplate) {
    final TemplateElement template = configuredTemplate.template();
    final TemplateReplacement templateReplacement = configuredTemplate.replacement();
    final ExternalLinkElement link = positions.link();
    final Optional<CheckError> replacedTemplate =
        templateReplacement
            .replaceFrom(text, template, link.end())
            .map(
                replacementEnd ->
                    createError(
                        link,
                        List.of(
                            new Replacement(
                                text.substring(link.begin(), template.begin()) + replacementEnd,
                                TRUNCATED_LINK_START
                                    + text.substring(positions.urlEnd(), template.begin())
                                    + replacementEnd,
                                templateReplacement.automatic()))));
    return replacedTemplate
        .or(
            () ->
                templateReplacement.extraction()
                    ? extractTemplate(positions, template)
                    : Optional.empty())
        .orElseGet(() -> createError(positions, InnerElement.of(template)));
  }

  private Optional<CheckError> extractTemplate(
      final LinkPositions positions, final TemplateElement template) {
    int extractionEnd = template.end();
    while (extractionEnd < positions.closeBracket()
        && isPunctuationAfterTemplate(text.charAt(extractionEnd))) {
      extractionEnd++;
    }
    if (extractionEnd != positions.closeBracket()) {
      return Optional.empty();
    }
    int extractionBegin = template.begin();
    while (extractionBegin > positions.textBegin()
        && isSeparatorBeforeTemplate(text.charAt(extractionBegin - 1))) {
      extractionBegin--;
    }
    final ExternalLinkElement link = positions.link();
    final String extracted = text.substring(extractionBegin, extractionEnd);
    if (extractionBegin == positions.textBegin()) {
      return Optional.of(createError(link, List.of(new Replacement(extracted, false))));
    }
    return Optional.of(
        createError(
            link,
            List.of(
                new Replacement(
                    text.substring(link.begin(), extractionBegin)
                        + text.substring(extractionEnd, link.end())
                        + extracted,
                    TRUNCATED_LINK + extracted,
                    true))));
  }

  private CheckError createError(final LinkPositions positions, final InnerElement inner) {
    final ExtraText extra = extraTextFinder.find(positions, inner);
    final ExternalLinkElement link = positions.link();
    final boolean extraReachesLinkEnd = extra.end() == positions.closeBracket();
    final List<Suggestion> suggestions = new ArrayList<>();
    final boolean extraReachesUrl = positions.urlEnd() >= extra.begin();
    if (extraReachesUrl && extraReachesLinkEnd) {
      suggestions.add(new Replacement(text.substring(inner.begin(), inner.end()), inner.full()));
    }
    if (!extraReachesUrl) {
      final String replacementEnd =
          LINK_END + text.substring(extra.begin(), positions.closeBracket());
      suggestions.add(
          new Replacement(
              text.substring(link.begin(), extra.begin()) + replacementEnd,
              TRUNCATED_LINK_START
                  + text.substring(positions.urlEnd(), extra.begin())
                  + replacementEnd,
              extra.automatic() || (inner.last() && extraReachesLinkEnd)));
    }
    if (extraReachesUrl) {
      suggestions.addAll(moveBeforeLink(positions, inner, extra));
    }
    final String displayedText = inner.displayedText();
    if (displayedText != null) {
      final String replacementEnd = displayedText + text.substring(inner.end(), link.end());
      suggestions.add(
          new Replacement(
              text.substring(link.begin(), inner.begin()) + replacementEnd,
              TRUNCATED_LINK_START
                  + text.substring(positions.urlEnd(), inner.begin())
                  + replacementEnd,
              false));
    }
    suggestions.add(new ExternalView(GT._T("External Viewer"), link.target()));
    return createError(link, suggestions);
  }

  private List<Replacement> moveBeforeLink(
      final LinkPositions positions, final InnerElement inner, final ExtraText extra) {
    int movedBegin = extra.begin();
    while (LinkPositions.isSpace(text.charAt(movedBegin))) {
      movedBegin++;
    }
    final String linkStart = text.substring(positions.link().begin(), movedBegin);
    final String label = TRUNCATED_LINK_START + text.substring(extra.begin(), movedBegin);
    final List<Replacement> replacements = new ArrayList<>();
    if (extra.shortEnd() < positions.closeBracket()) {
      replacements.add(
          moveBeforeLink(positions, movedBegin, extra.shortEnd(), linkStart, label, inner.first()));
    }
    if (extra.end() != extra.shortEnd() && extra.end() < positions.closeBracket()) {
      replacements.add(moveBeforeLink(positions, movedBegin, extra.end(), linkStart, label, false));
    }
    return replacements;
  }

  private Replacement moveBeforeLink(
      final LinkPositions positions,
      final int movedBegin,
      final int movedEnd,
      final String linkStart,
      final String label,
      final boolean automatic) {
    final String moved = text.substring(movedBegin, movedEnd);
    final String remaining = text.substring(movedEnd, positions.link().end());
    final String separatedRemaining =
        remaining.startsWith(SPACE) || linkStart.endsWith(SPACE) ? remaining : SPACE + remaining;
    return new Replacement(
        moved + linkStart + separatedRemaining, moved + label + separatedRemaining, automatic);
  }

  private static CheckError createError(
      final ExternalLinkElement link, final List<? extends Suggestion> suggestions) {
    return new CheckError(
        CheckAlgorithm513.ALGORITHM_NUMBER, link.begin(), link.end(), suggestions);
  }

  private static boolean isPunctuationAfterTemplate(final char character) {
    return LinkPositions.isSpace(character) || PUNCTUATION_AFTER_TEMPLATE.indexOf(character) >= 0;
  }

  private static boolean isSeparatorBeforeTemplate(final char character) {
    return LinkPositions.isSpace(character) || SEPARATORS_BEFORE_TEMPLATE.indexOf(character) >= 0;
  }
}
