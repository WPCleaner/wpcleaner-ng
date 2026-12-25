package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.analysis.template.TemplateElement;

public record ReferencesTemplates(Set<PageTitle> titles, List<TemplatePattern> patterns) {

  private static final String TEMPLATE_START = "\\{\\{[ ]?";
  private static final int TEMPLATE_START_LENGTH = 2;
  private static final char OPTIONAL_SPACE = ' ';
  private static final int NO_CHARACTER = -1;

  public ReferencesTemplates {
    titles = Set.copyOf(titles);
    patterns = List.copyOf(patterns);
  }

  public static ReferencesTemplates of(
      final List<String> names, final PageTitleNormalizer titleNormalizer) {
    final List<String> trimmedNames =
        names.stream().map(String::trim).filter(name -> !name.isEmpty()).toList();
    return new ReferencesTemplates(
        titleNormalizer.normalizeTemplateTitles(trimmedNames),
        trimmedNames.stream().flatMap(name -> TemplatePattern.of(name).stream()).toList());
  }

  public boolean isUsedIn(final PageAnalysis analysis) {
    return !findTemplates(analysis).isEmpty();
  }

  public List<TemplateElement> findTemplates(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final List<PatternMatcher> matchers =
        patterns.stream().map(pattern -> pattern.matcher(text)).toList();
    return analysis.getTemplates().stream()
        .filter(
            template ->
                titles.contains(template.title()) || matchesAnyPattern(text, template, matchers))
        .toList();
  }

  private static boolean matchesAnyPattern(
      final String text, final TemplateElement template, final List<PatternMatcher> matchers) {
    if (matchers.isEmpty()) {
      return false;
    }
    final int firstNameCharacter = firstNameCharacter(text, template.begin());
    return matchers.stream()
        .anyMatch(matcher -> matcher.matchesAt(template.begin(), firstNameCharacter));
  }

  private static int firstNameCharacter(final String text, final int templateBegin) {
    int index = templateBegin + TEMPLATE_START_LENGTH;
    if (index < text.length() && text.charAt(index) == OPTIONAL_SPACE) {
      index++;
    }
    return index < text.length() ? text.charAt(index) : NO_CHARACTER;
  }

  public record TemplatePattern(Pattern pattern, Optional<String> firstCharacters) {

    private static Optional<TemplatePattern> of(final String name) {
      final String firstCharacter = name.substring(0, 1);
      final String lowerCase = firstCharacter.toLowerCase(Locale.ROOT);
      final String upperCase = firstCharacter.toUpperCase(Locale.ROOT);
      final boolean letter = Character.isLetter(name.charAt(0));
      final String first = letter ? "[" + lowerCase + upperCase + "]" : firstCharacter;
      try {
        return Optional.of(
            new TemplatePattern(
                Pattern.compile(TEMPLATE_START + first + name.substring(1)),
                letter
                    ? Optional.of(lowerCase + upperCase)
                        .filter(characters -> characters.length() == 2)
                    : Optional.of(firstCharacter)
                        .filter(character -> Character.isDigit(character.charAt(0)))));
      } catch (final PatternSyntaxException _) {
        return Optional.empty();
      }
    }

    private PatternMatcher matcher(final String text) {
      return new PatternMatcher(this, pattern.matcher(text));
    }

    private boolean canStartWith(final int firstNameCharacter) {
      return firstCharacters
          .map(characters -> characters.indexOf(firstNameCharacter) >= 0)
          .orElse(true);
    }
  }

  private record PatternMatcher(TemplatePattern pattern, Matcher matcher) {
    boolean matchesAt(final int templateBegin, final int firstNameCharacter) {
      return pattern.canStartWith(firstNameCharacter)
          && matcher.region(templateBegin, matcher.regionEnd()).lookingAt();
    }
  }
}
