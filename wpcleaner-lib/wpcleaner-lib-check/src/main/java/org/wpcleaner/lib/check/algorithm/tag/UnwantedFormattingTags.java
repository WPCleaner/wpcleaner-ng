package org.wpcleaner.lib.check.algorithm.tag;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

public record UnwantedFormattingTags(int algorithm, HtmlTagType type, String wikiMarkup) {

  private static final List<Replacement> DELETION = List.of(new Replacement("", false));

  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() == CommonNamespaces.FILE.id) {
      return List.of();
    }
    final String text = analysis.getText();
    return new UnwantedTags(Set.of(type))
        .findComplete(analysis).stream()
            .map(tag -> new CheckError(algorithm, tag.begin(), tag.end(), replacements(text, tag)))
            .toList();
  }

  private List<Replacement> replacements(final String text, final Element tag) {
    if (!(tag instanceof final CompleteTagElement completeTag)) {
      return DELETION;
    }
    final String contents =
        text.substring(completeTag.startTag().end(), completeTag.endTag().begin());
    if (contents.isBlank()) {
      return DELETION;
    }
    return List.of(
        new Replacement(wikiMarkup + contents + wikiMarkup, false),
        new Replacement(contents, false));
  }
}
