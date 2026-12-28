package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a555;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm555 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 555;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return analysis.getClosedTags(WikiTagType.NOWIKI).stream()
        .map(tag -> Nowiki.of(analysis.getText(), tag))
        .filter(nowiki -> nowiki.isInPlainText(analysis.getText()))
        .filter(nowiki -> !startsParameterValue(analysis, nowiki.tag()))
        .map(nowiki -> createError(analysis, nowiki))
        .toList();
  }

  private static boolean startsParameterValue(
      final PageAnalysis analysis, final ClosedTagElement nowiki) {
    return Stream.concat(
            analysis.getTemplates().stream().flatMap(template -> template.parameters().stream()),
            analysis.getFunctions().stream().flatMap(function -> function.parameters().stream()))
        .anyMatch(parameter -> startsValue(analysis.getText(), parameter, nowiki));
  }

  private static boolean startsValue(
      final String text, final TemplateParameter parameter, final ClosedTagElement nowiki) {
    final int valueBegin = parameter.end() - parameter.value().length();
    return valueBegin <= nowiki.begin()
        && nowiki.end() <= parameter.end()
        && text.substring(valueBegin, nowiki.begin()).isBlank();
  }

  private static CheckError createError(final PageAnalysis analysis, final Nowiki nowiki) {
    final Word word = Word.around(analysis.getText(), nowiki.tag());
    return new CheckError(
        ALGORITHM_NUMBER,
        word.begin(),
        word.end(),
        NowikiRemoval.replacements(analysis, nowiki, word));
  }
}
