package org.wpcleaner.lib.check.algorithm.a0xx.a03x.a036;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.redirect.RedirectElement;
import org.wpcleaner.api.repository.magicword.MagicWord;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.NextCharacterFinder;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

@Component
public class CheckAlgorithm036 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 36;
  private static final String REDIRECT_MAGIC_WORD = "redirect";
  private static final String END_OF_WORD = "(?![\\p{L}\\p{N}_])";
  private static final Pattern SEPARATOR = Pattern.compile("[ \\t]*:?[ \\t]*");
  private static final int ASCII_LIMIT = 0x80;
  private static final Map<MagicWord, Optional<RedirectPattern>> REDIRECT_PATTERNS =
      new ConcurrentHashMap<>();

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final Optional<RedirectPattern> redirectPattern =
        analysis
            .getMagicWord(REDIRECT_MAGIC_WORD)
            .flatMap(
                magicWord ->
                    REDIRECT_PATTERNS.computeIfAbsent(magicWord, CheckAlgorithm036::createPattern));
    if (redirectPattern.isEmpty()) {
      return List.of();
    }
    final String text = analysis.getText();
    final Optional<Integer> redirectBegin = analysis.getRedirect().map(RedirectElement::begin);
    final TextExclusions exclusions = TextExclusions.of(analysis);
    final Set<Integer> linkBegins = getLinkBegins(analysis);
    final List<InternalLinkElement> internalLinks = analysis.getInternalLinks();
    final List<ExternalLinkElement> externalLinks = analysis.getExternalLinks();
    return findAliases(redirectPattern.get(), text)
        .filter(alias -> redirectBegin.filter(begin -> begin == alias.start()).isEmpty())
        .filter(alias -> !exclusions.contains(alias.start()))
        .filter(alias -> !isInsideInternalLink(alias, internalLinks))
        .filter(alias -> !isInsideUrl(alias, externalLinks))
        .filter(alias -> !isFollowedByLink(text, alias, linkBegins))
        .map(alias -> new CheckError(ALGORITHM_NUMBER, alias.start(), alias.end(), List.of()))
        .toList();
  }

  private static Optional<RedirectPattern> createPattern(final MagicWord magicWord) {
    if (magicWord.aliases().isEmpty()) {
      return Optional.empty();
    }
    final String alternatives =
        magicWord.aliases().stream().map(Pattern::quote).collect(Collectors.joining("|"));
    return Optional.of(
        new RedirectPattern(
            Pattern.compile(
                "(?:" + alternatives + ")" + END_OF_WORD,
                magicWord.caseSensitive() ? 0 : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE),
            findFirstCharacters(magicWord)));
  }

  private static @Nullable String findFirstCharacters(final MagicWord magicWord) {
    if (magicWord.aliases().stream().anyMatch(String::isEmpty)) {
      return null;
    }
    final String firstCharacters =
        magicWord.aliases().stream()
            .map(alias -> alias.substring(0, 1))
            .distinct()
            .collect(Collectors.joining());
    final boolean caseIndependent =
        magicWord.caseSensitive()
            || firstCharacters
                .chars()
                .allMatch(character -> character < ASCII_LIMIT && !Character.isLetter(character));
    return caseIndependent ? firstCharacters : null;
  }

  private static Stream<MatchResult> findAliases(
      final RedirectPattern redirectPattern, final String text) {
    final String firstCharacters = redirectPattern.firstCharacters();
    if (firstCharacters == null) {
      return redirectPattern.pattern().matcher(text).results();
    }
    final Matcher matcher =
        redirectPattern
            .pattern()
            .matcher(text)
            .useTransparentBounds(true)
            .useAnchoringBounds(false);
    final List<MatchResult> aliases = new ArrayList<>();
    final NextCharacterFinder aliasBegins = new NextCharacterFinder(text, firstCharacters);
    int index = aliasBegins.next(0);
    while (index < text.length()) {
      if (matcher.region(index, text.length()).lookingAt()) {
        aliases.add(matcher.toMatchResult());
        index = aliasBegins.next(Math.max(matcher.end(), index + 1));
      } else {
        index = aliasBegins.next(index + 1);
      }
    }
    return aliases.stream();
  }

  private static Set<Integer> getLinkBegins(final PageAnalysis analysis) {
    return Stream.of(
            analysis.getInternalLinks(),
            analysis.getCategories(),
            analysis.getImages(),
            analysis.getInterwikiLinks(),
            analysis.getLanguageLinks())
        .flatMap(List::stream)
        .map(Element::begin)
        .collect(Collectors.toUnmodifiableSet());
  }

  private static boolean isInsideInternalLink(
      final MatchResult alias, final List<InternalLinkElement> internalLinks) {
    return internalLinks.stream()
        .anyMatch(link -> link.begin() < alias.start() && alias.start() < link.end());
  }

  private static boolean isInsideUrl(
      final MatchResult alias, final List<ExternalLinkElement> externalLinks) {
    return externalLinks.stream()
        .anyMatch(
            link -> {
              final int urlBegin = link.bracketed() ? link.begin() + 1 : link.begin();
              return urlBegin < alias.start() && alias.start() < urlBegin + link.target().length();
            });
  }

  private static boolean isFollowedByLink(
      final String text, final MatchResult alias, final Set<Integer> linkBegins) {
    final Matcher separator = SEPARATOR.matcher(text).region(alias.end(), text.length());
    return separator.lookingAt() && linkBegins.contains(separator.end());
  }

  private record RedirectPattern(Pattern pattern, @Nullable String firstCharacters) {}
}
