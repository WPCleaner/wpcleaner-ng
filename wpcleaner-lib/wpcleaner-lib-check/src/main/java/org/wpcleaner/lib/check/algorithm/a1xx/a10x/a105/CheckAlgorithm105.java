package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a105;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.function.FunctionElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.api.analysis.title.TitleBuilder;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.IgnoredAreas;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;
import org.wpcleaner.lib.check.algorithm.TextExclusions;
import org.wpcleaner.lib.check.algorithm.TextLines;

@Component
public class CheckAlgorithm105 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 105;
  private static final int MIN_CLOSING_EQUALS = 2;
  private static final char EQUAL = '=';
  private static final char TABLE_CELL = '|';
  private static final String FUNCTION_TAG = "tag";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final IgnoredAreas ignoredAreas = findIgnoredAreas(analysis);
    final List<CheckError> errors = new ArrayList<>();
    int lineBegin = 0;
    while (lineBegin < text.length()) {
      final int lineEnd = TextLines.findLineEnd(text, lineBegin);
      final int contentEnd = SkippedCharacters.SPACES_AND_TABS.backward(text, lineBegin, lineEnd);
      final int closingEquals = countEqualsBefore(text, lineBegin, contentEnd);
      if (closingEquals >= MIN_CLOSING_EQUALS
          && !ignoredAreas.contains(contentEnd - closingEquals)) {
        final int headingBegin = skipCommentsAt(analysis.getComments(), lineBegin);
        final int openingEquals = countEqualsAfter(text, headingBegin, contentEnd);
        if (openingEquals < closingEquals && text.charAt(headingBegin) != TABLE_CELL) {
          final String heading =
              text.substring(headingBegin + openingEquals, contentEnd - closingEquals);
          errors.add(
              new CheckError(
                  ALGORITHM_NUMBER,
                  headingBegin,
                  contentEnd,
                  createReplacements(heading, openingEquals, closingEquals)));
        }
      }
      lineBegin = lineEnd + 1;
    }
    return errors;
  }

  private static int skipCommentsAt(final List<CommentElement> comments, final int index) {
    int afterComments = index;
    for (final CommentElement comment : comments) {
      if (comment.begin() > afterComments) {
        return afterComments;
      }
      if (comment.end() > afterComments) {
        afterComments = comment.end();
      }
    }
    return afterComments;
  }

  private static IgnoredAreas findIgnoredAreas(final PageAnalysis analysis) {
    return new IgnoredAreas(
        TextExclusions.of(analysis),
        Stream.<Stream<? extends Element>>of(
                analysis.getCompleteTags().stream()
                    .filter(
                        tag ->
                            HtmlTagType.CODE
                                .getNormalizedName()
                                .equals(tag.startTag().normalizedName())),
                analysis.getFunctions().stream().filter(CheckAlgorithm105::isTimelineFunction),
                analysis.getExternalLinks().stream())
            .<Element>flatMap(elements -> elements)
            .toList());
  }

  private static boolean isTimelineFunction(final FunctionElement function) {
    return FUNCTION_TAG.equals(function.magicWord())
        && function.parameters().stream()
            .findFirst()
            .map(TemplateParameter::value)
            .filter(
                tagName ->
                    WikiTagType.TIMELINE
                        .getNormalizedName()
                        .equals(tagName.trim().toLowerCase(Locale.ROOT)))
            .isPresent();
  }

  private static List<Replacement> createReplacements(
      final String heading, final int openingEquals, final int closingEquals) {
    final Stream<Integer> levels =
        openingEquals == 0 ? Stream.of(closingEquals) : Stream.of(openingEquals, closingEquals);
    return levels
        .map(level -> new Replacement(TitleBuilder.from(level, heading).build(), false))
        .toList();
  }

  private static int countEqualsBefore(final String text, final int begin, final int end) {
    int index = end;
    while (index > begin && text.charAt(index - 1) == EQUAL) {
      index--;
    }
    return end - index;
  }

  private static int countEqualsAfter(final String text, final int begin, final int end) {
    int index = begin;
    while (index < end && text.charAt(index) == EQUAL) {
      index++;
    }
    return index - begin;
  }
}
