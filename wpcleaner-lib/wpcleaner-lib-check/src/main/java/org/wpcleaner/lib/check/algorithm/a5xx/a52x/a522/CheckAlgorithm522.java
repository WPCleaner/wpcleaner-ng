package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a522;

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
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm522 implements CheckAlgorithm {

  static final int ALGORITHM_NUMBER = 522;
  private static final char NEW_LINE = '\n';

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<Element> invisibleElements = findInvisibleElements(analysis);
    return analysis.getTitles().stream()
        .filter(title -> isEmpty(analysis.getText(), title, invisibleElements))
        .map(title -> createError(analysis.getText(), title))
        .toList();
  }

  private static List<Element> findInvisibleElements(final PageAnalysis analysis) {
    final String text = analysis.getText();
    return Stream.<Element>concat(
            analysis.getComments().stream(),
            analysis.getClosedTags(WikiTagType.NOWIKI).stream()
                .filter(
                    tag ->
                        !(tag.element() instanceof final CompleteTagElement completeTag)
                            || text.substring(
                                    completeTag.startTag().end(), completeTag.endTag().begin())
                                .isBlank()))
        .toList();
  }

  private static boolean isEmpty(
      final String text, final TitleElement title, final List<Element> invisibleElements) {
    final int contentEnd = title.end() - title.level();
    int index = title.begin() + title.level();
    while (index < contentEnd) {
      final Optional<Element> invisibleElement = findElementAt(invisibleElements, index);
      if (invisibleElement.isPresent()) {
        index = invisibleElement.get().end();
      } else if (Character.isWhitespace(text.charAt(index))) {
        index++;
      } else {
        return false;
      }
    }
    return true;
  }

  private static Optional<Element> findElementAt(final List<Element> elements, final int index) {
    return elements.stream().filter(element -> element.begin() == index).findFirst();
  }

  private static CheckError createError(final String text, final TitleElement title) {
    final int end =
        title.end() < text.length() && text.charAt(title.end()) == NEW_LINE
            ? title.end() + 1
            : title.end();
    return new CheckError(
        ALGORITHM_NUMBER, title.begin(), end, List.of(new Replacement("", false)));
  }
}
