package org.wpcleaner.lib.check.algorithm.a0xx.a01x.a016;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.Outermost;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm016 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 16;
  private static final String PARAMETER_ONLY_TEMPLATES = "only_templates";
  private static final char PIPE = '|';
  private static final Set<ControlCharacter> CONTROLS_KEPT_IN_TITLES =
      Set.of(ControlCharacter.SOFT_HYPHEN, ControlCharacter.ZERO_WIDTH_SPACE);
  private static final int LINK_START_LENGTH = 2;

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final WikiCacheKey<EnabledControlCharacters> cachedEnabledControlCharacters =
      new WikiCacheKey<>(this::createEnabledControlCharacters);

  public CheckAlgorithm016(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository.getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER);
    final EnabledControlCharacters enabled =
        wikiCacheRepository.getCached(analysis.getWiki(), cachedEnabledControlCharacters);
    final List<Element> areas =
        configuration.getBoolean(PARAMETER_ONLY_TEMPLATES)
            ? Outermost.of(analysis.getTemplates())
            : List.of(new Area(0, analysis.getText().length()));
    return areas.stream().flatMap(area -> analyzeArea(analysis, enabled, area).stream()).toList();
  }

  private EnabledControlCharacters createEnabledControlCharacters(final WikiDefinition wiki) {
    return new EnabledControlCharacters(
        checkWikiRepository.getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER));
  }

  private static List<CheckError> analyzeArea(
      final PageAnalysis analysis, final EnabledControlCharacters enabled, final Element area) {
    final String text = analysis.getText();
    final List<CheckError> errors = new ArrayList<>();
    int index = area.begin();
    while (index < area.end()) {
      if (!ControlCharacter.mayStartControl(text.charAt(index))) {
        index++;
        continue;
      }
      final int codePoint = text.codePointAt(index);
      if (enabled.find(codePoint).isPresent()) {
        final int begin = index > area.begin() ? text.offsetByCodePoints(index, -1) : index;
        final int end = findEnd(text, index, area.end(), enabled);
        errors.add(
            createError(
                analysis, index, ControlCharacterRange.of(text, begin, end, enabled), begin, end));
        index = end;
      } else {
        index += Character.charCount(codePoint);
      }
    }
    return List.copyOf(errors);
  }

  private static int findEnd(
      final String text,
      final int control,
      final int areaEnd,
      final EnabledControlCharacters enabled) {
    int end = control + Character.charCount(text.codePointAt(control));
    while (end < areaEnd
        && (enabled.find(text.codePointBefore(end)).isPresent()
            || enabled.find(text.codePointAt(end)).isPresent())) {
      end += Character.charCount(text.codePointAt(end));
    }
    return end;
  }

  private static CheckError createError(
      final PageAnalysis analysis,
      final int firstControl,
      final ControlCharacterRange range,
      final int begin,
      final int end) {
    final boolean automatic =
        range.automatic()
            && analysis.getTitle().codePoints().noneMatch(range.controls()::contains)
            && isFixableInRedirect(analysis, firstControl, range)
            && !isInLinkTarget(analysis, firstControl)
            && !hasControlKeptInLinkTarget(analysis, begin, end);
    final String original = range.original();
    final String replacement = range.replacement();
    final List<Suggestion> suggestions = new ArrayList<>();
    range.controls().stream().map(CheckAlgorithm016::createInformation).forEach(suggestions::add);
    if (!replacement.equals(original)) {
      suggestions.add(
          new Replacement(replacement, GT._T("Remove all control characters"), automatic));
    }
    if (!automatic || replacement.equals(original)) {
      range.alternatives().stream()
          .filter(alternative -> !alternative.equals(original) && !alternative.equals(replacement))
          .forEach(alternative -> suggestions.add(new Replacement(alternative, false)));
    }
    return new CheckError(ALGORITHM_NUMBER, begin, end, suggestions);
  }

  private static Information createInformation(final int codePoint) {
    return new Information(
        String.format(
            Locale.ROOT,
            "U+%04X – %s",
            codePoint,
            ControlCharacter.of(codePoint).map(ControlCharacter::description).orElse("")));
  }

  private static boolean isFixableInRedirect(
      final PageAnalysis analysis, final int firstControl, final ControlCharacterRange range) {
    return analysis
        .getRedirect()
        .map(
            redirect ->
                analysis.getCategories().stream()
                        .anyMatch(category -> contains(category, firstControl))
                    || (range.safeInRedirect() && contains(redirect.link(), firstControl)))
        .orElse(true);
  }

  private static boolean isInLinkTarget(final PageAnalysis analysis, final int firstControl) {
    final String text = analysis.getText();
    return analysis.getInternalLinks().stream()
        .filter(link -> contains(link, firstControl))
        .findFirst()
        .filter(link -> link.anchor() != null)
        .filter(link -> firstControl < findTargetEnd(text, link) - 1)
        .isPresent();
  }

  private static boolean hasControlKeptInLinkTarget(
      final PageAnalysis analysis, final int begin, final int end) {
    final String text = analysis.getText();
    return IntStream.range(begin, end)
        .filter(
            index ->
                ControlCharacter.of(text.charAt(index))
                    .filter(CONTROLS_KEPT_IN_TITLES::contains)
                    .isPresent())
        .anyMatch(
            index ->
                analysis.getInternalLinks().stream()
                    .filter(link -> !isRedirectLink(analysis, link))
                    .anyMatch(
                        link ->
                            link.begin() + LINK_START_LENGTH <= index
                                && index < findTargetEnd(text, link)));
  }

  private static boolean isRedirectLink(
      final PageAnalysis analysis, final InternalLinkElement link) {
    return analysis
        .getRedirect()
        .filter(redirect -> redirect.link().begin() == link.begin())
        .isPresent();
  }

  private static int findTargetEnd(final String text, final InternalLinkElement link) {
    return link.text() == null ? link.textEnd() : text.indexOf(PIPE, link.begin());
  }

  private static boolean contains(final Element element, final int index) {
    return element.begin() <= index && index < element.end();
  }

  private record Area(int begin, int end) implements Element {}
}
