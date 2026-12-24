package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a538;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;
import org.wpcleaner.lib.check.algorithm.TextLines;

@Component
public class CheckAlgorithm538 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 538;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return analysis.getTitles().stream()
        .map(title -> findTrailingWhitespace(analysis, title))
        .flatMap(Optional::stream)
        .toList();
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(
        GlobalFix.firstReplacements(GT._T("Remove whitespace characters"), this::analyze));
  }

  private static Optional<CheckError> findTrailingWhitespace(
      final PageAnalysis analysis, final TitleElement title) {
    final String text = analysis.getText();
    final List<CommentElement> comments = analysis.getComments();
    final int lineEnd = findLineEndAfterComments(text, comments, title.end());
    final int begin = SkippedCharacters.SPACES_AND_TABS.backward(text, title.end(), lineEnd);
    if (begin == lineEnd) {
      return Optional.empty();
    }
    return Optional.of(
        new CheckError(ALGORITHM_NUMBER, begin, lineEnd, List.of(new Replacement("", true))));
  }

  private static int findLineEndAfterComments(
      final String text, final List<CommentElement> comments, final int from) {
    int lineEnd = TextLines.findLineEnd(text, from);
    for (final CommentElement comment : comments) {
      if (comment.begin() < lineEnd && lineEnd < comment.end()) {
        lineEnd = TextLines.findLineEnd(text, comment.end());
      }
    }
    return lineEnd;
  }
}
