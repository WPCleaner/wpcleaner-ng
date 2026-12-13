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
import org.wpcleaner.api.analysis.function.FunctionElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.api.analysis.title.TitleBuilder;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.IgnoredAreas;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

@Component
public class CheckAlgorithm105 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 105;
  private static final int MIN_CLOSING_EQUALS = 2;
  private static final char EQUAL = '=';
  private static final char TABLE_CELL = '|';
  private static final char NEW_LINE = '\n';
  private static final String TRAILING_WHITESPACE = " \t";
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
      final int lineEnd = findLineEnd(text, lineBegin);
      final int contentEnd = skipWhitespaceBefore(text, lineBegin, lineEnd);
      final int closingEquals = countEqualsBefore(text, lineBegin, contentEnd);
      final int openingEquals = countEqualsAfter(text, lineBegin, contentEnd);
      if (closingEquals >= MIN_CLOSING_EQUALS
          && openingEquals < closingEquals
          && text.charAt(lineBegin) != TABLE_CELL
          && !ignoredAreas.contains(contentEnd - closingEquals)) {
        final String heading =
            text.substring(lineBegin + openingEquals, contentEnd - closingEquals);
        errors.add(
            new CheckError(
                ALGORITHM_NUMBER,
                lineBegin,
                contentEnd,
                createReplacements(heading, openingEquals, closingEquals)));
      }
      lineBegin = lineEnd + 1;
    }
    return errors;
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

  private static int skipWhitespaceBefore(final String text, final int begin, final int end) {
    int index = end;
    while (index > begin && TRAILING_WHITESPACE.indexOf(text.charAt(index - 1)) >= 0) {
      index--;
    }
    return index;
  }

  private static int findLineEnd(final String text, final int from) {
    final int newLine = text.indexOf(NEW_LINE, from);
    return newLine < 0 ? text.length() : newLine;
  }
}
