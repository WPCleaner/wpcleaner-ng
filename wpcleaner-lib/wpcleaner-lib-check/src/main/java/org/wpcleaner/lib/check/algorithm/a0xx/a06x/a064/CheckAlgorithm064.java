package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a064;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.category.CategoryElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.analysis.template.TemplateBuilder;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.configuration.WPCleanerParameter;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm064 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 64;
  private static final char APOSTROPHE = '\'';
  private static final char UNDERSCORE = '_';
  private static final char SPACE = ' ';
  private static final char PIPE = '|';
  private static final String PUNCTUATION = " ,.:";

  private final WPCleanerConfigurationRepository wpcleanerRepository;

  public CheckAlgorithm064(final WPCleanerConfigurationRepository wpcleanerRepository) {
    this.wpcleanerRepository = wpcleanerRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String apostropheTemplate =
        wpcleanerRepository
            .getConfiguration(analysis.getWiki())
            .getString(WPCleanerParameter.APOSTROPHE_TEMPLATE)
            .orElse(null);
    return Stream.of(
            analysis.getInternalLinks().stream()
                .flatMap(
                    link ->
                        createErrors(
                            analysis.getText(),
                            link,
                            link.leadingColon(),
                            LinkTextMatch.find(analysis, link),
                            apostropheTemplate)),
            analysis.getInterwikiLinks().stream()
                .flatMap(
                    link ->
                        createErrors(
                            analysis.getText(),
                            link,
                            link.leadingColon(),
                            LinkTextMatch.find(analysis, link),
                            apostropheTemplate)),
            analysis.getCategories().stream()
                .filter(category -> isSortKeySameAsCategory(analysis, category))
                .map(category -> createError(analysis.getText(), category)))
        .flatMap(Function.identity())
        .sorted(Comparator.comparingInt(CheckError::begin))
        .toList();
  }

  private static boolean isSortKeySameAsCategory(
      final PageAnalysis analysis, final CategoryElement category) {
    final String sortKey = category.sortKey();
    return sortKey != null
        && analysis
            .normalizeTitle(sortKey, CommonNamespaces.MAIN.id)
            .filter(title -> title.equals(category.title()))
            .isPresent();
  }

  private static CheckError createError(final String text, final CategoryElement category) {
    final int pipe = text.lastIndexOf(PIPE, category.end());
    return new CheckError(
        ALGORITHM_NUMBER,
        category.begin(),
        category.end(),
        List.of(new Replacement(text.substring(category.begin(), pipe) + "]]", false)));
  }

  private static Stream<CheckError> createErrors(
      final String text,
      final Element link,
      final boolean leadingColon,
      final Optional<LinkTextMatch> match,
      @Nullable final String apostropheTemplate) {
    return match.stream()
        .map(found -> createError(text, link, leadingColon, found, apostropheTemplate));
  }

  private static CheckError createError(
      final String text,
      final Element link,
      final boolean leadingColon,
      final LinkTextMatch match,
      @Nullable final String apostropheTemplate) {
    final int begin =
        match.risk() ? LinkTextMatch.skipApostrophesBackward(text, link.begin()) : link.begin();
    final int punctuationEnd = findPunctuationBetweenApostrophes(text, link.end());
    final int end =
        match.risk() ? LinkTextMatch.skipApostrophesForward(text, punctuationEnd) : punctuationEnd;
    final Set<String> replacements =
        createReplacements(
            leadingColon,
            match,
            text.substring(begin, link.begin()),
            createTrailingTexts(text.substring(link.end(), punctuationEnd), match.automatic()),
            text.substring(punctuationEnd, end),
            apostropheTemplate);
    final String automaticReplacement = replacements.iterator().next();
    return new CheckError(
        ALGORITHM_NUMBER,
        begin,
        end,
        replacements.stream()
            .map(
                replacement ->
                    new Replacement(
                        replacement, match.automatic() && replacement.equals(automaticReplacement)))
            .toList());
  }

  private static int findPunctuationBetweenApostrophes(final String text, final int linkEnd) {
    final int punctuationBegin = LinkTextMatch.skipApostrophesForward(text, linkEnd);
    int punctuationEnd = punctuationBegin;
    while (punctuationEnd < text.length()
        && PUNCTUATION.indexOf(text.charAt(punctuationEnd)) >= 0) {
      punctuationEnd++;
    }
    final int end = LinkTextMatch.skipApostrophesForward(text, punctuationEnd);
    final boolean balanced =
        punctuationBegin > linkEnd && end - punctuationEnd == punctuationBegin - linkEnd;
    return balanced ? end : linkEnd;
  }

  private static List<String> createTrailingTexts(
      final String trailingText, final boolean automatic) {
    if (trailingText.isEmpty()) {
      return List.of(trailingText);
    }
    final String punctuation = trailingText.replace(String.valueOf(APOSTROPHE), "");
    return automatic ? List.of(trailingText, punctuation) : List.of(punctuation, trailingText);
  }

  private static Set<String> createReplacements(
      final boolean leadingColon,
      final LinkTextMatch match,
      final String prefix,
      final List<String> trailingTexts,
      final String suffix,
      @Nullable final String apostropheTemplate) {
    final List<String> linkTexts = List.of(match.text(), match.text().replace(UNDERSCORE, SPACE));
    final Set<String> replacements = new LinkedHashSet<>();
    for (final String before : withoutApostrophes(match.before())) {
      for (final String after : withoutApostrophes(match.after())) {
        for (final String linkText : linkTexts) {
          for (final String trailingText : trailingTexts) {
            final String replacement =
                before
                    + InternalLinkBuilder.to(linkText).withColon(leadingColon).build()
                    + after
                    + trailingText;
            addReplacements(replacements, prefix, replacement, suffix, apostropheTemplate);
          }
        }
      }
    }
    return replacements;
  }

  private static List<String> withoutApostrophes(final String padding) {
    return List.of(padding, padding.replace(String.valueOf(APOSTROPHE), ""));
  }

  private static void addReplacements(
      final Set<String> replacements,
      final String prefix,
      final String replacement,
      final String suffix,
      @Nullable final String apostropheTemplate) {
    replacements.add(prefix + replacement + suffix);
    if (apostropheTemplate != null && !(prefix + suffix).isEmpty()) {
      final String apostrophe = TemplateBuilder.from(apostropheTemplate).build();
      final String replacedPrefix = prefix.replace(String.valueOf(APOSTROPHE), apostrophe);
      final String replacedSuffix = suffix.replace(String.valueOf(APOSTROPHE), apostrophe);
      replacements.add(replacedPrefix + replacement + replacedSuffix);
      replacements.add(replacedPrefix + replacement + suffix);
      replacements.add(prefix + replacement + replacedSuffix);
    }
  }
}
