package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a046;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.IgnoredAreas;
import org.wpcleaner.lib.check.algorithm.TextExclusions;
import org.wpcleaner.lib.check.algorithm.TitleTemplateLinks;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm046 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 46;
  static final String LINK_START = "[[";
  static final String LINK_END = "]]";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm046(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final ClosingBrackets closingBrackets =
        ClosingBrackets.of(analysis, findIgnoredAreas(analysis));
    final TitleTemplateLinks titleTemplateLinks =
        TitleTemplateLinks.of(
            analysis,
            checkWikiRepository
                .getConfiguration(analysis.getWiki())
                .getAlgorithm(ALGORITHM_NUMBER)
                .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of())));
    final List<CheckError> errors = new ArrayList<>();
    int index = text.indexOf(LINK_END);
    while (index >= 0) {
      final int end = index + LINK_END.length();
      if (!closingBrackets.isIgnored(index)) {
        errors.add(
            titleTemplateLinks.byEnd().containsKey(end)
                ? titleTemplateLinks
                    .byEnd()
                    .get(end)
                    .createFalsePositive(ALGORITHM_NUMBER, index, end)
                : closingBrackets.createError(index));
      }
      index = text.indexOf(LINK_END, index + LINK_END.length());
    }
    return errors;
  }

  private static IgnoredAreas findIgnoredAreas(final PageAnalysis analysis) {
    return new IgnoredAreas(
        TextExclusions.of(analysis),
        Stream.<List<? extends Element>>of(
                analysis.getTags(),
                analysis.getCompleteTags().stream()
                    .filter(
                        tag ->
                            HtmlTagType.CODE
                                .getNormalizedName()
                                .equals(tag.startTag().normalizedName()))
                    .toList())
            .<Element>flatMap(List::stream)
            .toList());
  }
}
