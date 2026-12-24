package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

final class TagsCrossingLinks {

  private static final String WHITESPACE = " \n";

  private final Page page;

  TagsCrossingLinks(final Page page) {
    this.page = page;
  }

  Optional<CheckError> analyze(final CompleteTagElement tag) {
    if (tag.is(HtmlTagType.CODE)) {
      return Optional.empty();
    }
    return page.links().stream()
        .filter(link -> link.isCrossedBy(tag))
        .findFirst()
        .map(link -> createError(tag, link));
  }

  private CheckError createError(final CompleteTagElement tag, final Link link) {
    final int closingBegin = tag.endTag().begin();
    if (closingBegin < link.end() || !page.containsOnly(link.end(), closingBegin, WHITESPACE)) {
      return new CheckError(
          CheckAlgorithm539.ERROR_NUMBER, tag.begin(), tag.startTag().end(), List.of());
    }
    final String text = page.text();
    final String replacement =
        text.substring(tag.begin(), link.textEnd())
            + text.substring(closingBegin, tag.end())
            + text.substring(link.textEnd(), closingBegin);
    return new CheckError(
        CheckAlgorithm539.ERROR_NUMBER,
        tag.begin(),
        tag.end(),
        List.of(new Replacement(replacement, true)));
  }
}
