package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a551;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.TextExclusions;
import org.wpcleaner.lib.check.algorithm.tag.ApostropheFormatting;
import org.wpcleaner.lib.check.algorithm.tag.NowikiTags;

@Component
public class CheckAlgorithm551 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 551;
  private static final Pattern FORMATTING_ONLY_LINE =
      Pattern.compile(
          "(?md)^ *+(?:(?:" + NowikiTags.REGEX + "|" + ApostropheFormatting.REGEX + ") *+)++$");

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final TextExclusions exclusions = TextExclusions.of(analysis);
    return FORMATTING_ONLY_LINE
        .matcher(analysis.getText())
        .results()
        .filter(match -> !exclusions.contains(match.start()))
        .map(match -> new Line(match.start(), match.end(), match.group()))
        .filter(line -> !NowikiUsage.hasVisibleContent(analysis, line))
        .map(line -> createError(analysis, line))
        .toList();
  }

  private static CheckError createError(final PageAnalysis analysis, final Line line) {
    final int removalEnd = Math.min(line.end() + 1, analysis.getText().length());
    final boolean automatic =
        analysis.getPageTitle().isInMainNamespace()
            && Apostrophes.areBalanced(line.content())
            && !NowikiUsage.hasUnclosedTag(analysis, line)
            && !endsTemplateParameter(analysis, removalEnd);
    return new CheckError(
        ALGORITHM_NUMBER, line.begin(), removalEnd, List.of(new Replacement("", automatic)));
  }

  private static boolean endsTemplateParameter(final PageAnalysis analysis, final int index) {
    return analysis.getTemplates().stream()
        .map(TemplateElement::parameters)
        .flatMap(List::stream)
        .anyMatch(parameter -> parameter.end() == index);
  }
}
