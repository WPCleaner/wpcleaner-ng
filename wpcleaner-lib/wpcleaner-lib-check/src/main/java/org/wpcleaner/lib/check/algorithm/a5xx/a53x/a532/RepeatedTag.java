package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.TextLines;

final class RepeatedTag {

  private static final String SEPARATORS = "\n<>[]{}|";
  private static final Set<TagType> TYPES =
      Set.of(
          HtmlTagType.CODE,
          HtmlTagType.EM,
          HtmlTagType.FONT,
          HtmlTagType.S,
          HtmlTagType.STRIKE,
          HtmlTagType.STRONG,
          HtmlTagType.SUB,
          HtmlTagType.SUP,
          HtmlTagType.TT,
          HtmlTagType.U);

  private final PageAnalysis analysis;
  private final TagPairing pairing;

  RepeatedTag(final PageAnalysis analysis, final TagPairing pairing) {
    this.analysis = analysis;
    this.pairing = pairing;
  }

  Optional<CheckError> analyze(final TagElement previous, final TagElement tag) {
    if (!previous.normalizedName().equals(tag.normalizedName())
        || TYPES.stream().noneMatch(tag::is)
        || analysis.getPageTitle().namespace() == CommonNamespaces.TEMPLATE.id
        || hasSeparatorBetween(previous, tag)) {
      return Optional.empty();
    }
    return Optional.of(
        new CheckError(
            CheckAlgorithm532.ALGORITHM_NUMBER,
            tag.begin(),
            tag.end(),
            List.of(new Replacement(AreaAnalyzer.closingTag(tag), isAutomatic(previous, tag)))));
  }

  private boolean hasSeparatorBetween(final TagElement previous, final TagElement tag) {
    return analysis
        .getText()
        .substring(previous.end(), tag.begin())
        .chars()
        .anyMatch(character -> SEPARATORS.indexOf(character) >= 0);
  }

  private boolean isAutomatic(final TagElement previous, final TagElement tag) {
    final String text = analysis.getText();
    final int lineBegin = text.lastIndexOf('\n', previous.begin() - 1) + 1;
    final int lineEnd = TextLines.findLineEnd(text, tag.end());
    return tag.attributes().isEmpty()
        && pairing.tagsWithin(lineBegin, lineEnd).stream()
            .noneMatch(
                other ->
                    !other.equals(previous)
                        && !other.equals(tag)
                        && other.normalizedName().equals(tag.normalizedName()));
  }
}
