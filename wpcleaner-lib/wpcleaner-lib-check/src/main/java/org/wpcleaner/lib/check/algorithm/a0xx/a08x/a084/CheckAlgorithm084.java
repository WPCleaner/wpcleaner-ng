package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a084;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.TableOfContentsEdit;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm084 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 84;
  private static final String PARAMETER_LEVEL = "level";
  private static final String PARAMETER_TEXTS = "texts";
  private static final int DEFAULT_MAX_LEVEL = 2;

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm084(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<TitleElement> titles = analysis.getTitles();
    if (titles.isEmpty()) {
      return List.of();
    }
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final int maxLevel = getMaxLevel(configuration);
    final List<String> texts = configuration.getUnsplitStrings(PARAMETER_TEXTS);
    return IntStream.range(0, titles.size())
        .filter(index -> titles.get(index).level() <= maxLevel)
        .mapToObj(
            index ->
                analyzeSection(
                    analysis,
                    titles.get(index),
                    index + 1 < titles.size()
                        ? Optional.of(titles.get(index + 1))
                        : Optional.empty(),
                    texts))
        .flatMap(Optional::stream)
        .toList();
  }

  private static int getMaxLevel(final CheckAlgorithmConfiguration configuration) {
    return configuration
        .getString(PARAMETER_LEVEL)
        .map(String::trim)
        .filter(level -> !level.isEmpty() && level.chars().allMatch(Character::isDigit))
        .map(Integer::parseInt)
        .orElse(DEFAULT_MAX_LEVEL);
  }

  private static Optional<CheckError> analyzeSection(
      final PageAnalysis analysis,
      final TitleElement title,
      final Optional<TitleElement> nextTitle,
      final List<String> texts) {
    if (nextTitle.filter(next -> next.level() > title.level()).isPresent()) {
      return Optional.empty();
    }
    final String text = analysis.getText();
    final int sectionEnd = nextTitle.map(TitleElement::begin).orElse(text.length());
    Optional<CommentElement> firstComment = Optional.empty();
    int index = title.end();
    while (index < sectionEnd) {
      final Optional<CommentElement> comment = findCommentAt(analysis, index);
      if (comment.isPresent()) {
        firstComment = firstComment.or(() -> comment);
        index = comment.get().end();
      } else if (Character.isWhitespace(text.charAt(index))) {
        index++;
      } else {
        return Optional.empty();
      }
    }
    final int errorEnd = firstComment.map(CommentElement::begin).orElse(sectionEnd);
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            title.begin(),
            errorEnd,
            createSuggestions(
                text.substring(title.begin(), title.end()), nextTitle, title, texts)));
  }

  private static Optional<CommentElement> findCommentAt(
      final PageAnalysis analysis, final int index) {
    return analysis.getComments().stream().filter(comment -> comment.begin() == index).findFirst();
  }

  private static List<Suggestion> createSuggestions(
      final String titleText,
      final Optional<TitleElement> nextTitle,
      final TitleElement title,
      final List<String> texts) {
    final List<Suggestion> suggestions = new ArrayList<>();
    texts.forEach(
        added ->
            suggestions.add(
                new Replacement(titleText + "\n" + added + "\n\n", GT._T("Add %s", added), false)));
    suggestions.add(new Replacement("", GT._T("Delete section"), false));
    if (nextTitle.filter(next -> next.level() == title.level()).isPresent()) {
      suggestions.add(new TableOfContentsEdit());
    }
    return List.copyOf(suggestions);
  }
}
