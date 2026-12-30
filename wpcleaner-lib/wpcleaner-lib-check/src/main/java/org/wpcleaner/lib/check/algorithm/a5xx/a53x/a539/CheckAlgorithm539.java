package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm539 implements CheckAlgorithm {

  static final int ERROR_NUMBER = 539;

  @Override
  public int number() {
    return ERROR_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final Page page = Page.of(analysis);
    final MisnestedTags misnestedTags = new MisnestedTags(page);
    final TagsCrossingLinks tagsCrossingLinks = new TagsCrossingLinks(page);
    final TagsCrossingTables tagsCrossingTables = new TagsCrossingTables(page);
    final TagsCrossingBlocks tagsCrossingBlocks = new TagsCrossingBlocks(page);
    final BlocksInsideTags blocksInsideTags = new BlocksInsideTags(page);
    final CrossingFormattings crossingFormattings = new CrossingFormattings(page);
    final Stream<CheckError> tagErrors =
        page.tags().stream()
            .map(
                tag ->
                    misnestedTags
                        .analyze(tag)
                        .or(() -> tagsCrossingLinks.analyze(tag))
                        .or(() -> tagsCrossingTables.analyze(tag))
                        .or(() -> tagsCrossingBlocks.analyze(tag))
                        .or(() -> blocksInsideTags.analyze(tag)))
            .flatMap(Optional::stream);
    final Stream<CheckError> formattingErrors =
        analysis.getFormattings().stream()
            .map(crossingFormattings::analyze)
            .flatMap(Optional::stream);
    return Stream.of(
            tagErrors, formattingErrors, new FormattingsCrossingFormattings(page).analyze())
        .flatMap(errors -> errors)
        .sorted((first, second) -> Integer.compare(first.begin(), second.begin()))
        .toList();
  }
}
