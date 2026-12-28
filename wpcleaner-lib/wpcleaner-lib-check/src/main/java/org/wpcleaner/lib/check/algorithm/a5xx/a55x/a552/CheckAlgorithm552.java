package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a552;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.cache.WikiCacheKey;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.TextLines;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm552 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 552;
  private static final String PARAMETER_IGNORE_TEMPLATES = "ignore_templates";
  private static final String TABLE_END_NAME = "!";
  private static final char CLOSING_BRACE = '}';
  private static final char OPENING_BRACE = '{';
  private static final String NOWIKI = "<nowiki/>";

  private final CheckWikiConfigurationRepository checkWikiRepository;
  private final WikiCacheRepository wikiCacheRepository;
  private final NamespaceRepository namespaceRepository;
  private final WikiCacheKey<Set<PageTitle>> cachedIgnoredTemplates =
      new WikiCacheKey<>(this::createIgnoredTemplates);

  public CheckAlgorithm552(
      final CheckWikiConfigurationRepository checkWikiRepository,
      final WikiCacheRepository wikiCacheRepository,
      final NamespaceRepository namespaceRepository) {
    this.checkWikiRepository = checkWikiRepository;
    this.wikiCacheRepository = wikiCacheRepository;
    this.namespaceRepository = namespaceRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<Transclusion> candidates = findTransclusionsFollowedByClosingBrace(analysis);
    if (candidates.isEmpty()) {
      return List.of();
    }
    final Set<PageTitle> ignored =
        wikiCacheRepository.getCached(analysis.getWiki(), cachedIgnoredTemplates);
    final UnclosedBraces unclosedBraces = UnclosedBraces.of(analysis);
    return candidates.stream()
        .filter(candidate -> !isIgnored(ignored, candidate))
        .filter(candidate -> !isTableEnd(analysis.getText(), candidate))
        .filter(candidate -> !unclosedBraces.areClosedAfter(candidate))
        .map(candidate -> createError(analysis.getText(), candidate))
        .toList();
  }

  private static List<Transclusion> findTransclusionsFollowedByClosingBrace(
      final PageAnalysis analysis) {
    final String text = analysis.getText();
    return Stream.concat(
            analysis.getTemplates().stream()
                .filter(template -> isClosingBrace(text, template.end()))
                .map(Transclusion::of),
            analysis.getFunctions().stream()
                .filter(function -> isClosingBrace(text, function.end()))
                .map(function -> Transclusion.of(analysis, function)))
        .sorted((first, second) -> Integer.compare(first.begin(), second.begin()))
        .toList();
  }

  private static boolean isClosingBrace(final String text, final int index) {
    return index < text.length() && text.charAt(index) == CLOSING_BRACE;
  }

  private static boolean isIgnored(final Set<PageTitle> ignored, final Transclusion candidate) {
    return candidate.title().filter(ignored::contains).isPresent();
  }

  private static boolean isTableEnd(final String text, final Transclusion candidate) {
    return TABLE_END_NAME.equals(candidate.name())
        && TextLines.isLineBeginIgnoringSpaces(text, candidate.begin());
  }

  private Set<PageTitle> createIgnoredTemplates(final WikiDefinition wiki) {
    final PageTitleNormalizer normalizer = namespaceRepository.getTitleNormalizer(wiki);
    return checkWikiRepository
        .getAlgorithmConfiguration(wiki, ALGORITHM_NUMBER)
        .getStrings(PARAMETER_IGNORE_TEMPLATES)
        .stream()
        .map(name -> normalizer.normalize(name, CommonNamespaces.TEMPLATE.id))
        .flatMap(Optional::stream)
        .collect(Collectors.toUnmodifiableSet());
  }

  private static CheckError createError(final String text, final Transclusion transclusion) {
    final int begin = transclusion.begin();
    final int end = transclusion.end();
    final List<Replacement> replacements = new ArrayList<>();
    if (hasExtraOpeningBraceInArguments(text, transclusion)) {
      replacements.add(
          new Replacement(
              text.substring(begin, end - 1) + NOWIKI + text.substring(end - 1, end + 1),
              "{{...}" + NOWIKI + "}}",
              false));
    }
    if (areBracesBalancedOnLines(text, transclusion)) {
      replacements.add(
          new Replacement(
              text.substring(begin, end) + NOWIKI + CLOSING_BRACE,
              "{{...}}" + NOWIKI + "}",
              false));
    }
    replacements.add(new Replacement(text.substring(begin, end), "{{...}}", false));
    return new CheckError(ALGORITHM_NUMBER, begin, end + 1, replacements);
  }

  private static boolean hasExtraOpeningBraceInArguments(
      final String text, final Transclusion transclusion) {
    return transclusion.argumentsBegin().stream()
        .anyMatch(
            argumentsBegin -> {
              final String arguments = text.substring(argumentsBegin, transclusion.end() - 2);
              return count(arguments, OPENING_BRACE) > count(arguments, CLOSING_BRACE);
            });
  }

  private static boolean areBracesBalancedOnLines(
      final String text, final Transclusion transclusion) {
    final int linesBegin = text.lastIndexOf('\n', transclusion.begin()) + 1;
    final String lines =
        text.substring(linesBegin, TextLines.findLineEnd(text, transclusion.end()));
    return count(lines, OPENING_BRACE) == count(lines, CLOSING_BRACE);
  }

  private static long count(final String text, final char character) {
    return text.chars().filter(current -> current == character).count();
  }
}
