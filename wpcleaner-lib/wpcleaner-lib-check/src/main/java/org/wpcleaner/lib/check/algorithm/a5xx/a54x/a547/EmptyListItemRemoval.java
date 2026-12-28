package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a547;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.listitem.ListItemElement;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

record EmptyListItemRemoval(int begin, int end, boolean automatic) {

  private static final char NEW_LINE = '\n';
  private static final String LIST_CHARACTERS = "*#:;";

  static EmptyListItemRemoval of(final PageAnalysis analysis, final ListItemElement listItem) {
    final String text = analysis.getText();
    final boolean followedByListItem = isListCharacter(text, listItem.end() + 1);
    final boolean removesOwnLineBreak =
        isNewLine(text, listItem.end())
            && (followedByListItem || isNewLine(text, listItem.end() + 1));
    final boolean afterEmptyLine =
        isNewLine(text, listItem.begin() - 1) && isNewLine(text, listItem.begin() - 2);
    final boolean removesPreviousLineBreak = afterEmptyLine && !removesOwnLineBreak;
    final boolean separatedFromPreviousList =
        listItem.begin() == 0 || afterEmptyLine || isAfterTitleOrParagraph(analysis, listItem);
    return new EmptyListItemRemoval(
        removesPreviousLineBreak ? listItem.begin() - 1 : listItem.begin(),
        removesOwnLineBreak ? listItem.end() + 1 : listItem.end(),
        (!followedByListItem || separatedFromPreviousList)
            && !isInTemplateOrImage(analysis, listItem));
  }

  CheckError toError(final int algorithm) {
    return new CheckError(algorithm, begin, end, List.of(new Replacement("", automatic)));
  }

  private static boolean isNewLine(final String text, final int index) {
    return index >= 0 && index < text.length() && text.charAt(index) == NEW_LINE;
  }

  private static boolean isListCharacter(final String text, final int index) {
    return index < text.length() && LIST_CHARACTERS.indexOf(text.charAt(index)) >= 0;
  }

  private static boolean isAfterTitleOrParagraph(
      final PageAnalysis analysis, final ListItemElement listItem) {
    final int previousLineLastIndex = listItem.begin() - 2;
    return isNewLine(analysis.getText(), listItem.begin() - 1)
        && Stream.concat(analysis.getTitles().stream(), analysis.getParagraphs().stream())
            .anyMatch(element -> contains(element, previousLineLastIndex));
  }

  private static boolean isInTemplateOrImage(
      final PageAnalysis analysis, final ListItemElement listItem) {
    return Stream.of(analysis.getTemplates(), analysis.getFunctions(), analysis.getImages())
        .flatMap(List::stream)
        .anyMatch(element -> contains(element, listItem.begin()));
  }

  private static boolean contains(final Element element, final int index) {
    return element.begin() <= index && index < element.end();
  }
}
