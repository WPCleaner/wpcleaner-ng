package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a049;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.api.analysis.title.TitleBuilder;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.tag.UnwantedTags;

@Component
public class CheckAlgorithm049 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 49;
  private static final char LINE_END = '\n';
  private static final Map<TagType, Integer> LEVELS =
      Map.of(
          HtmlTagType.H1, 1,
          HtmlTagType.H2, 2,
          HtmlTagType.H3, 3,
          HtmlTagType.H4, 4,
          HtmlTagType.H5, 5,
          HtmlTagType.H6, 6);
  private static final UnwantedTags UNWANTED_TAGS =
      new UnwantedTags(
          Set.of(
              HtmlTagType.H1,
              HtmlTagType.H2,
              HtmlTagType.H3,
              HtmlTagType.H4,
              HtmlTagType.H5,
              HtmlTagType.H6,
              HtmlTagType.H7,
              HtmlTagType.H8,
              HtmlTagType.H9));

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    return UNWANTED_TAGS.findComplete(analysis).stream()
        .filter(CompleteTagElement.class::isInstance)
        .map(CompleteTagElement.class::cast)
        .map(
            tag ->
                new CheckError(ALGORITHM_NUMBER, tag.begin(), tag.end(), replacements(text, tag)))
        .toList();
  }

  private static List<Replacement> replacements(final String text, final CompleteTagElement tag) {
    final String title = text.substring(tag.startTag().end(), tag.endTag().begin());
    if (!isAloneOnLine(text, tag) || title.indexOf(LINE_END) >= 0) {
      return List.of();
    }
    return tag.startTag()
        .type()
        .map(LEVELS::get)
        .map(level -> List.of(new Replacement(TitleBuilder.from(level, title).build(), false)))
        .orElse(List.of());
  }

  private static boolean isAloneOnLine(final String text, final Element tag) {
    final boolean atLineBegin = tag.begin() == 0 || text.charAt(tag.begin() - 1) == LINE_END;
    final boolean atLineEnd = tag.end() == text.length() || text.charAt(tag.end()) == LINE_END;
    return atLineBegin && atLineEnd;
  }
}
