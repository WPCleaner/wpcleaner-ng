package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a536;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;

@Component
public class CheckAlgorithm536 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 536;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final Set<Integer> spanOrLinkTagBegins =
        analysis.getTags().stream()
            .filter(tag -> tag.is(HtmlTagType.SPAN) || tag.is(HtmlTagType.A))
            .map(TagElement::begin)
            .collect(Collectors.toSet());
    return analysis.getCompleteTags(HtmlTagType.SPAN).stream()
        .filter(span -> spanOrLinkTagBegins.contains(span.end()))
        .filter(span -> hasTrailingSpaces(text, span))
        .map(span -> toError(text, span))
        .toList();
  }

  private static boolean hasTrailingSpaces(final String text, final CompleteTagElement span) {
    final int contentEnd = span.endTag().begin();
    final int trimmedEnd = trimmedContentEnd(text, span);
    return trimmedEnd < contentEnd && trimmedEnd > span.startTag().end();
  }

  private static int trimmedContentEnd(final String text, final CompleteTagElement span) {
    final int contentBegin = span.startTag().end();
    final int contentEnd = span.endTag().begin();
    return SkippedCharacters.SPACES.backward(text, contentBegin, contentEnd);
  }

  private static CheckError toError(final String text, final CompleteTagElement span) {
    final int trimmedEnd = trimmedContentEnd(text, span);
    final String spacesMovedAfterSpan =
        text.substring(span.begin(), trimmedEnd)
            + text.substring(span.endTag().begin(), span.end())
            + text.substring(trimmedEnd, span.endTag().begin());
    return new CheckError(
        ALGORITHM_NUMBER,
        span.begin(),
        span.end(),
        List.of(new Replacement(spacesMovedAfterSpan, false)));
  }
}
