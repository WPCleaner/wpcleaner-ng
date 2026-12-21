package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a532;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

final class IdOnlyTag {

  private static final String ID_ATTRIBUTE = "id";
  private static final Set<TagType> TYPES =
      Set.of(HtmlTagType.DIV, HtmlTagType.FONT, HtmlTagType.SPAN);

  private IdOnlyTag() {}

  static Optional<CheckError> analyze(final String text, final TagElement tag) {
    if (TYPES.stream().noneMatch(tag::is) || !hasOnlyIdAttribute(tag)) {
      return Optional.empty();
    }
    final String closed = text.substring(tag.begin(), tag.end()) + AreaAnalyzer.closingTag(tag);
    return Optional.of(
        new CheckError(
            CheckAlgorithm532.ALGORITHM_NUMBER,
            tag.begin(),
            tag.end(),
            List.of(new Replacement(closed, true))));
  }

  private static boolean hasOnlyIdAttribute(final TagElement tag) {
    return !tag.attributes().isEmpty()
        && tag.attributes().stream()
            .allMatch(attribute -> ID_ATTRIBUTE.equalsIgnoreCase(attribute.name()));
  }
}
