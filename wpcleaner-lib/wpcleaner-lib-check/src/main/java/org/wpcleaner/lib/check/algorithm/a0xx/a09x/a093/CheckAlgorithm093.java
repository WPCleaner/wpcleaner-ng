package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a093;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm093 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 93;
  private static final List<String> PREFIXES =
      List.of("http://", "http:/", "http:", "https://", "https:/", "https:");
  private static final String COMPLETE_PREFIX_END = "//";
  private static final String SECURE_PREFIX = "https://";
  private static final Set<String> PREFIXES_REPLACED_BY_SECURE =
      Set.of("http://", "https:", "https:/");

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final boolean automaticAllowed = analysis.getPageTitle().namespace() % 2 == 0;
    return analysis.getExternalLinks().stream()
        .flatMap(
            link ->
                findPrefixesInTarget(analysis, link)
                    .or(() -> findPrefixesAroundBegin(analysis, link))
                    .map(prefixes -> createError(analysis, link, prefixes, automaticAllowed))
                    .stream())
        .toList();
  }

  private static Optional<DoublePrefix> findPrefixesInTarget(
      final PageAnalysis analysis, final ExternalLinkElement link) {
    final String target = link.target();
    final int prefixBegin = link.bracketed() ? link.begin() + 1 : link.begin();
    return PREFIXES.stream()
        .filter(first -> startsWith(target, 0, first))
        .flatMap(
            first ->
                PREFIXES.stream()
                    .filter(second -> startsWith(target, first.length(), second))
                    .map(
                        second ->
                            new DoublePrefix(
                                link.begin(),
                                prefixBegin,
                                skipCharacters(
                                    analysis, prefixBegin, first.length() + second.length()),
                                first,
                                second)))
        .findFirst();
  }

  private static int skipCharacters(
      final PageAnalysis analysis, final int begin, final int characterCount) {
    int index = begin;
    int remaining = characterCount;
    while (remaining > 0) {
      final int current = index;
      final Optional<CommentElement> comment =
          analysis.getComments().stream().filter(element -> element.begin() == current).findFirst();
      if (comment.isPresent()) {
        index = comment.get().end();
      } else {
        index++;
        remaining--;
      }
    }
    return index;
  }

  private static Optional<DoublePrefix> findPrefixesAroundBegin(
      final PageAnalysis analysis, final ExternalLinkElement link) {
    if (link.bracketed()) {
      return Optional.empty();
    }
    final String text = analysis.getText();
    final Optional<String> second =
        PREFIXES.stream().filter(prefix -> startsWith(link.target(), 0, prefix)).findFirst();
    final Optional<String> first =
        PREFIXES.stream()
            .filter(prefix -> startsWith(text, link.begin() - prefix.length(), prefix))
            .findFirst();
    return first.flatMap(
        firstPrefix ->
            second.map(
                secondPrefix ->
                    new DoublePrefix(
                        link.begin() - firstPrefix.length(),
                        link.begin() - firstPrefix.length(),
                        link.begin() + secondPrefix.length(),
                        firstPrefix,
                        secondPrefix)));
  }

  private static boolean startsWith(final String text, final int index, final String prefix) {
    return text.regionMatches(true, index, prefix, 0, prefix.length());
  }

  private static CheckError createError(
      final PageAnalysis analysis,
      final ExternalLinkElement link,
      final DoublePrefix prefixes,
      final boolean automaticAllowed) {
    final String first = prefixes.first().toLowerCase(Locale.ROOT);
    final String second = prefixes.second().toLowerCase(Locale.ROOT);
    final Stream<Replacement> replacements =
        first.equals(second)
            ? Stream.of(createReplacement(analysis, link, prefixes, first, true))
            : Stream.of(
                    createReplacementWithDifferentPrefix(analysis, link, prefixes, second, first),
                    createReplacementWithDifferentPrefix(analysis, link, prefixes, first, second))
                .flatMap(Optional::stream);
    return new CheckError(
        ALGORITHM_NUMBER,
        prefixes.errorBegin(),
        link.end(),
        replacements
            .map(
                replacement ->
                    new Replacement(
                        replacement.text(),
                        replacement.automatic() && automaticAllowed && !prefixes.hasComment()))
            .toList());
  }

  private static Optional<Replacement> createReplacementWithDifferentPrefix(
      final PageAnalysis analysis,
      final ExternalLinkElement link,
      final DoublePrefix prefixes,
      final String kept,
      final String removed) {
    if (!kept.endsWith(COMPLETE_PREFIX_END)) {
      return Optional.empty();
    }
    return Optional.of(
        createReplacement(
            analysis,
            link,
            prefixes,
            kept,
            SECURE_PREFIX.equals(kept) && PREFIXES_REPLACED_BY_SECURE.contains(removed)));
  }

  private static Replacement createReplacement(
      final PageAnalysis analysis,
      final ExternalLinkElement link,
      final DoublePrefix prefixes,
      final String kept,
      final boolean automatic) {
    final String text = analysis.getText();
    return new Replacement(
        text.substring(prefixes.errorBegin(), prefixes.prefixBegin())
            + kept
            + text.substring(prefixes.prefixEnd(), link.end()),
        automatic);
  }

  private record DoublePrefix(
      int errorBegin, int prefixBegin, int prefixEnd, String first, String second) {
    boolean hasComment() {
      return prefixEnd - prefixBegin > first.length() + second.length();
    }
  }
}
