package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a075;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.listitem.ListItemElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm075 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 75;
  private static final String LIST_CHARACTERS = "*#";
  private static final char INDENT = ':';
  private static final char NEW_LINE = '\n';

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() % 2 != 0) {
      return List.of();
    }
    final String text = analysis.getText();
    final List<ListItemElement> items = analysis.getListItems();
    final List<CheckError> errors = new ArrayList<>();
    for (int index = 0; index < items.size(); index++) {
      final ListItemElement listItem = items.get(index);
      if (isListCharacter(listItem.prefix().charAt(0))) {
        errors.addAll(analyzeIndentedItems(text, items, index));
      }
    }
    return errors;
  }

  private static List<CheckError> analyzeIndentedItems(
      final String text, final List<ListItemElement> items, final int listItemIndex) {
    final String listPrefix = items.get(listItemIndex).prefix();
    final List<CheckError> errors = new ArrayList<>();
    boolean emptyLine = false;
    for (int index = listItemIndex + 1; index < items.size(); index++) {
      final ListItemElement previous = items.get(index - 1);
      final ListItemElement current = items.get(index);
      final int nextLineBegin = skipNewLines(text, previous.end());
      emptyLine |= nextLineBegin > previous.end() + 1;
      final int indentLength = countIndents(current.prefix());
      if (current.begin() != nextLineBegin
          || indentLength == 0
          || indentLength >= current.prefix().length()
          || !isListCharacter(current.prefix().charAt(indentLength))) {
        return errors;
      }
      final int keptLength = Math.min(listPrefix.length(), indentLength);
      final String replacement =
          listPrefix.substring(0, keptLength)
              + text.substring(current.begin() + keptLength, current.end());
      final boolean automatic = !emptyLine && indentLength <= listPrefix.length();
      errors.add(
          new CheckError(
              ALGORITHM_NUMBER,
              current.begin(),
              current.end(),
              List.of(new Replacement(replacement, automatic))));
    }
    return errors;
  }

  private static boolean isListCharacter(final char character) {
    return LIST_CHARACTERS.indexOf(character) >= 0;
  }

  private static int skipNewLines(final String text, final int begin) {
    int index = begin;
    while (index < text.length() && text.charAt(index) == NEW_LINE) {
      index++;
    }
    return index;
  }

  private static int countIndents(final String prefix) {
    int count = 0;
    while (count < prefix.length() && prefix.charAt(count) == INDENT) {
      count++;
    }
    return count;
  }
}
