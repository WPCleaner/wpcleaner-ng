package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a097;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.toc.TablesOfContents;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm097 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 97;

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm097(final CheckWikiConfigurationRepository checkWikiRepository) {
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
    final int firstTitleBegin = titles.getFirst().begin();
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    return TablesOfContents.find(analysis, configuration).stream()
        .filter(toc -> hasMaterialBefore(analysis, toc, firstTitleBegin))
        .map(toc -> new CheckError(ALGORITHM_NUMBER, toc.begin(), toc.end(), List.of()))
        .toList();
  }

  private static boolean hasMaterialBefore(
      final PageAnalysis analysis, final Element toc, final int firstTitleBegin) {
    final String text = analysis.getText();
    final List<CommentElement> comments = analysis.getComments();
    return IntStream.range(toc.end(), firstTitleBegin)
        .filter(index -> !Character.isWhitespace(text.charAt(index)))
        .anyMatch(index -> isOutsideComments(comments, index));
  }

  private static boolean isOutsideComments(final List<CommentElement> comments, final int index) {
    return comments.stream()
        .noneMatch(comment -> comment.begin() <= index && index < comment.end());
  }
}
