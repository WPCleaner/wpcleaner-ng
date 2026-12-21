package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm532 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 532;

  private static final Set<TagType> CHECKED_TYPES =
      Set.of(
          HtmlTagType.ABBR,
          HtmlTagType.B,
          HtmlTagType.BIG,
          HtmlTagType.BLOCKQUOTE,
          HtmlTagType.CENTER,
          HtmlTagType.CODE,
          HtmlTagType.DIV,
          HtmlTagType.EM,
          HtmlTagType.FONT,
          HtmlTagType.H1,
          HtmlTagType.H2,
          HtmlTagType.H3,
          HtmlTagType.H4,
          HtmlTagType.H5,
          HtmlTagType.H6,
          HtmlTagType.H7,
          HtmlTagType.H8,
          HtmlTagType.H9,
          HtmlTagType.I,
          HtmlTagType.LI,
          HtmlTagType.OL,
          HtmlTagType.P,
          HtmlTagType.S,
          HtmlTagType.SMALL,
          HtmlTagType.SPAN,
          HtmlTagType.STRIKE,
          HtmlTagType.STRONG,
          HtmlTagType.SUB,
          HtmlTagType.SUP,
          HtmlTagType.TABLE,
          HtmlTagType.TD,
          HtmlTagType.TR,
          HtmlTagType.TT,
          HtmlTagType.U,
          HtmlTagType.UL);

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final TagPairing pairing = TagPairing.of(analysis);
    final AreaAnalyzer areaAnalyzer = new AreaAnalyzer(analysis, pairing, AreaOverlap.of(analysis));
    final TagContexts contexts = new TagContexts(analysis, pairing);
    final RepeatedTag repeatedTag = new RepeatedTag(analysis, pairing);
    final List<CheckError> errors = new ArrayList<>();
    Optional<TagElement> previous = Optional.empty();
    for (final TagElement tag : pairing.tags()) {
      if (!pairing.isUnpairedStartTag(tag)) {
        continue;
      }
      if (isChecked(tag)) {
        errors.add(analyzeTag(analysis, contexts, areaAnalyzer, repeatedTag, previous, tag));
      }
      previous = Optional.of(tag);
    }
    return errors;
  }

  private static boolean isChecked(final TagElement tag) {
    return CHECKED_TYPES.stream().anyMatch(tag::is);
  }

  private static CheckError analyzeTag(
      final PageAnalysis analysis,
      final TagContexts contexts,
      final AreaAnalyzer areaAnalyzer,
      final RepeatedTag repeatedTag,
      final Optional<TagElement> previous,
      final TagElement tag) {
    return IdOnlyTag.analyze(analysis.getText(), tag)
        .or(() -> analyzeInContext(contexts, areaAnalyzer, tag))
        .or(() -> repeatedTagError(repeatedTag, previous, tag))
        .orElseGet(() -> new CheckError(ALGORITHM_NUMBER, tag.begin(), tag.end(), List.of()));
  }

  private static Optional<CheckError> analyzeInContext(
      final TagContexts contexts, final AreaAnalyzer areaAnalyzer, final TagElement tag) {
    return contexts
        .of(tag)
        .map(Supplier::get)
        .flatMap(Optional::stream)
        .map(areaAnalyzer::analyze)
        .flatMap(Optional::stream)
        .findFirst();
  }

  private static Optional<CheckError> repeatedTagError(
      final RepeatedTag repeatedTag, final Optional<TagElement> previous, final TagElement tag) {
    return previous.flatMap(before -> repeatedTag.analyze(before, tag));
  }
}
