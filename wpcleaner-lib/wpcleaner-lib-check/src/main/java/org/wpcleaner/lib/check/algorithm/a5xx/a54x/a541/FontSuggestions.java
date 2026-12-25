package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a541;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

record FontSuggestions(PageAnalysis analysis) {

  private static final String ELIDED_CONTENT = "...";
  private static final char LINE_BREAK = '\n';

  CheckError toError(final CompleteTagElement tag) {
    return surroundingSpan(tag)
        .map(span -> error(span.begin(), span.end(), List.of()))
        .orElseGet(() -> error(tag.begin(), tag.end(), List.of(replacement(tag))));
  }

  private Optional<CompleteTagElement> surroundingSpan(final CompleteTagElement font) {
    final String text = analysis.getText();
    return analysis.getCompleteTags(HtmlTagType.SPAN).stream()
        .filter(
            span ->
                span.startTag().end() <= font.begin()
                    && font.end() <= span.endTag().begin()
                    && text.substring(span.startTag().end(), font.begin()).isBlank()
                    && text.substring(font.end(), span.endTag().begin()).isBlank())
        .findFirst();
  }

  private Replacement replacement(final CompleteTagElement tag) {
    final TagRewriting rewriting = new TagRewriting(analysis.getText(), tag);
    final boolean mainNamespace = analysis.getPageTitle().namespace() == CommonNamespaces.MAIN.id;
    if (tag.startTag().attributes().isEmpty()) {
      return new Replacement(
          rewriting.content(), GT._T("Remove %s tags", tag.startTag().name()), mainNamespace);
    }
    final FontStyle style = FontStyle.of(tag.startTag());
    final String span = HtmlTagType.SPAN.getNormalizedName();
    final String text = rewriting.styled(span, style.declarations(), style.keptAttributes());
    final boolean automatic =
        mainNamespace
            && style.safe()
            && rewriting.content().indexOf(LINE_BREAK) < 0
            && !isInTableCell(tag);
    return new Replacement(text, label(text, rewriting.content()), automatic);
  }

  private static String label(final String text, final String content) {
    final String span = HtmlTagType.SPAN.getNormalizedName();
    final int contentBegin = text.length() - content.length() - TagRewriting.endTag(span).length();
    return text.substring(0, contentBegin) + ELIDED_CONTENT + TagRewriting.endTag(span);
  }

  private boolean isInTableCell(final CompleteTagElement tag) {
    return analysis.getTables().stream()
        .flatMap(table -> table.rows().stream())
        .flatMap(row -> row.cells().stream())
        .anyMatch(cell -> cell.begin() <= tag.begin() && tag.end() <= cell.end());
  }

  private static CheckError error(
      final int begin, final int end, final List<Replacement> replacements) {
    return new CheckError(CheckAlgorithm541.ALGORITHM_NUMBER, begin, end, replacements);
  }
}
