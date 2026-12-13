package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a103;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.function.FunctionElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.Innermost;

@Component
public class CheckAlgorithm103 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 103;
  private static final String PIPE_MAGIC_WORD = "!";
  private static final String PIPE = "|";
  private static final int LINK_END_LENGTH = "]]".length();

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return findPipeMagicWords(analysis)
        .flatMap(pipe -> createError(analysis, pipe).stream())
        .toList();
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(
        GlobalFix.firstReplacements(GT._T("Replace all pipe magic words"), this::analyze));
  }

  private static Optional<CheckError> createError(
      final PageAnalysis analysis, final FunctionElement pipe) {
    return Innermost.find(analysis.getInternalLinks(), pipe.begin())
        .map(link -> createError(analysis, link, pipe));
  }

  private static CheckError createError(
      final PageAnalysis analysis, final InternalLinkElement link, final FunctionElement pipe) {
    if (isInsideTransclusionOfLink(analysis, link, pipe)) {
      return new CheckError(
          ALGORITHM_NUMBER,
          pipe.begin(),
          pipe.end(),
          CheckErrorStatus.FALSE_POSITIVE,
          List.of(),
          List.of());
    }
    final String text = analysis.getText();
    if (text.substring(link.begin(), pipe.begin()).contains(PIPE)
        || hasPipeMagicWordBefore(analysis, link, pipe)) {
      return new CheckError(ALGORITHM_NUMBER, pipe.begin(), pipe.end(), List.of());
    }
    final boolean textFollows = !text.substring(pipe.end(), link.end() - LINK_END_LENGTH).isBlank();
    return new CheckError(
        ALGORITHM_NUMBER, pipe.begin(), pipe.end(), List.of(new Replacement(PIPE, textFollows)));
  }

  private static Stream<FunctionElement> findPipeMagicWords(final PageAnalysis analysis) {
    return analysis.getFunctions().stream()
        .filter(function -> PIPE_MAGIC_WORD.equals(function.magicWord()));
  }

  private static boolean hasPipeMagicWordBefore(
      final PageAnalysis analysis, final InternalLinkElement link, final FunctionElement pipe) {
    return findPipeMagicWords(analysis)
        .anyMatch(other -> other.begin() > link.begin() && other.end() <= pipe.begin());
  }

  private static boolean isInsideTransclusionOfLink(
      final PageAnalysis analysis, final InternalLinkElement link, final FunctionElement pipe) {
    return Stream.<List<? extends Element>>of(
            analysis.getTemplates(), analysis.getFunctions(), analysis.getParameters())
        .flatMap(List::stream)
        .filter(transclusion -> !transclusion.equals(pipe))
        .filter(transclusion -> transclusion.begin() > link.begin())
        .anyMatch(pipe::isInside);
  }
}
