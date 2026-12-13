package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.algorithm.Innermost;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierLinkFinder;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnElement;

final class IsbnLinkFinder {

  private static final char COLON = ':';

  private final PageAnalysis analysis;
  private final String text;
  private final IsbnCorrections corrections;

  IsbnLinkFinder(final PageAnalysis analysis, final IsbnCorrections corrections) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.corrections = corrections;
  }

  Optional<CheckError> findSpecialPageLink(final IsbnElement isbn, final int algorithm) {
    if (isbn.isTemplateParameter()) {
      return Optional.empty();
    }
    final String isbnText = text.substring(isbn.begin(), isbn.end());
    return Innermost.find(analysis.getInternalLinks(), isbn.begin())
        .filter(link -> isbnText.equals(link.text()))
        .filter(this::isSpecialPage)
        .map(
            link ->
                new CheckError(
                    algorithm,
                    link.begin(),
                    link.end(),
                    IdentifierLinkFinder.toReplacements(corrections.of(isbn))));
  }

  private boolean isSpecialPage(final InternalLinkElement link) {
    final String target =
        link.target().startsWith(String.valueOf(COLON))
            ? link.target().substring(1)
            : link.target();
    final int colon = target.indexOf(COLON);
    return colon > 0
        && analysis
            .getNamespace(CommonNamespaces.SPECIAL.id)
            .filter(namespace -> namespace.isPossibleName(target.substring(0, colon).trim()))
            .isPresent();
  }
}
