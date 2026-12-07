package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a076;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm076 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 76;
  private static final String ENCODED_SPACE = "%20";
  private static final String SPACE = " ";
  private static final char OPEN = '[';
  private static final char CLOSE = ']';

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return Stream.concat(
            analysis.getInternalLinks().stream()
                .filter(CheckAlgorithm076::hasEncodedSpace)
                .map(CheckAlgorithm076::internalLinkError),
            analysis.getExternalLinks().stream()
                .filter(link -> isInsideDoubleBrackets(analysis.getText(), link))
                .filter(link -> link.target().contains(ENCODED_SPACE))
                .map(link -> externalLinkError(analysis.getText(), link)))
        .toList();
  }

  private static boolean hasEncodedSpace(final InternalLinkElement link) {
    final String anchor = link.anchor();
    return link.target().contains(ENCODED_SPACE)
        || (anchor != null && anchor.contains(ENCODED_SPACE));
  }

  private static CheckError internalLinkError(final InternalLinkElement link) {
    final String anchor = link.anchor();
    final String replacement =
        InternalLinkBuilder.to(decodeSpaces(link.target()))
            .withAnchor(anchor == null ? null : decodeSpaces(anchor))
            .withText(link.text())
            .withColon(link.leadingColon())
            .build();
    return new CheckError(
        ALGORITHM_NUMBER, link.begin(), link.end(), List.of(new Replacement(replacement, true)));
  }

  private static String decodeSpaces(final String value) {
    return value.replace(ENCODED_SPACE, SPACE);
  }

  private static boolean isInsideDoubleBrackets(final String text, final ExternalLinkElement link) {
    return link.begin() > 0
        && text.charAt(link.begin() - 1) == OPEN
        && link.end() < text.length()
        && text.charAt(link.end()) == CLOSE;
  }

  private static CheckError externalLinkError(final String text, final ExternalLinkElement link) {
    return new CheckError(
        ALGORITHM_NUMBER,
        link.begin() - 1,
        link.end() + 1,
        List.of(new Replacement(text.substring(link.begin(), link.end()), true)));
  }
}
