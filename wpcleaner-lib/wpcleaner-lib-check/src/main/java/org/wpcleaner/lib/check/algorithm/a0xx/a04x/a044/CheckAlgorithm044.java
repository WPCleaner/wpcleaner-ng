package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a044;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.formatting.FormattingMarkup;
import org.wpcleaner.api.analysis.formatting.FormattingType;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.TitleReplacement;

@Component
public class CheckAlgorithm044 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 44;
  private static final char APOSTROPHE = '\'';

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(GlobalFix.firstReplacements(GT._T("Fix all bold headlines"), this::analyze));
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() % 2 != 0) {
      return List.of();
    }
    final List<CompleteTagElement> extensionTags = findExtensionTags(analysis);
    final List<FormattingElement> bolds =
        analysis.getFormattings().stream()
            .filter(formatting -> formatting.type() == FormattingType.BOLD)
            .filter(bold -> extensionTags.stream().noneMatch(bold::isInside))
            .toList();
    return analysis.getTitles().stream()
        .map(title -> analyzeTitle(analysis, title, bolds, extensionTags))
        .flatMap(Optional::stream)
        .toList();
  }

  private static List<CompleteTagElement> findExtensionTags(final PageAnalysis analysis) {
    return analysis.getCompleteTags().stream()
        .filter(tag -> tag.startTag().type().filter(WikiTagType.class::isInstance).isPresent())
        .toList();
  }

  private static Optional<CheckError> analyzeTitle(
      final PageAnalysis analysis,
      final TitleElement title,
      final List<FormattingElement> bolds,
      final List<CompleteTagElement> extensionTags) {
    final List<FormattingElement> titleBolds =
        bolds.stream()
            .filter(bold -> bold.begin() >= title.begin() && bold.begin() < title.end())
            .toList();
    if (titleBolds.isEmpty()) {
      return Optional.empty();
    }
    final boolean closed = titleBolds.stream().allMatch(bold -> bold.closing() != null);
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            title.begin(),
            title.end(),
            closed
                ? List.of(createReplacement(analysis, title, titleBolds, extensionTags))
                : List.of()));
  }

  private static Replacement createReplacement(
      final PageAnalysis analysis,
      final TitleElement title,
      final List<FormattingElement> titleBolds,
      final List<CompleteTagElement> extensionTags) {
    final StringBuilder fixedTitle =
        new StringBuilder(analysis.getText().substring(title.begin(), title.end()));
    titleBolds.stream()
        .flatMap(
            bold -> Stream.concat(Stream.of(bold.opening()), Stream.ofNullable(bold.closing())))
        .sorted(Comparator.comparingInt(FormattingMarkup::begin).reversed())
        .forEach(
            markup ->
                fixedTitle.delete(markup.begin() - title.begin(), markup.end() - title.begin()));
    return new Replacement(
        fixedTitle.toString(),
        isWholeContent(analysis.getText(), title, titleBolds.getFirst(), extensionTags)
            && TitleReplacement.isReliable(analysis, title));
  }

  private static boolean isWholeContent(
      final String text,
      final TitleElement title,
      final FormattingElement bold,
      final List<CompleteTagElement> extensionTags) {
    final int contentBegin = skipWhitespaceForward(text, title.begin() + title.level());
    int contentEnd = skipWhitespaceBackward(text, title.end() - title.level());
    boolean tagFound = true;
    while (tagFound) {
      final int currentEnd = contentEnd;
      tagFound = false;
      for (final CompleteTagElement tag : extensionTags) {
        if (tag.end() == currentEnd) {
          contentEnd = skipWhitespaceBackward(text, tag.begin());
          tagFound = true;
        }
      }
    }
    return isOnlyApostrophes(text.substring(contentBegin, bold.begin()))
        && isOnlyApostrophes(text.substring(bold.end(), contentEnd));
  }

  private static boolean isOnlyApostrophes(final String text) {
    return text.chars().allMatch(character -> character == APOSTROPHE);
  }

  private static int skipWhitespaceForward(final String text, final int begin) {
    int index = begin;
    while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
      index++;
    }
    return index;
  }

  private static int skipWhitespaceBackward(final String text, final int end) {
    int index = end;
    while (index > 0 && Character.isWhitespace(text.charAt(index - 1))) {
      index--;
    }
    return index;
  }
}
