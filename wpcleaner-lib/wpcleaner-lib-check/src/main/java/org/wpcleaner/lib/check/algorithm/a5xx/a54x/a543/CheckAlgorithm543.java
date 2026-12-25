package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a543;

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
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm543 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 543;

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<Element> pipeHolders =
        Stream.<List<? extends Element>>of(
                analysis.getComments(),
                analysis.getTemplates(),
                analysis.getFunctions(),
                analysis.getParameters())
            .<Element>flatMap(List::stream)
            .toList();
    return analysis.getExternalLinks().stream()
        .filter(ExternalLinkElement::bracketed)
        .flatMap(link -> createError(analysis, link, pipeHolders).stream())
        .toList();
  }

  private static Optional<CheckError> createError(
      final PageAnalysis analysis,
      final ExternalLinkElement link,
      final List<Element> pipeHolders) {
    return PipedLink.find(analysis.getText(), link, pipeHolders)
        .map(
            pipedLink ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    link.begin(),
                    link.end(),
                    pipedLink.replacements(analysis.getPageTitle().isInMainNamespace())));
  }
}
