package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;

public final class IdentifierValues {

  private IdentifierValues() {}

  public static Optional<TemplateParameter> findParameter(
      final TemplateElement template, final int index) {
    return template.parameters().stream()
        .filter(parameter -> parameter.begin() <= index && index < parameter.end())
        .findFirst();
  }

  public static String cleanNumber(
      final PageAnalysis analysis,
      final int begin,
      final int end,
      final String possibleCharacters) {
    final String text = analysis.getText();
    final StringBuilder number = new StringBuilder();
    int index = begin;
    while (index < end) {
      final Optional<Integer> skippedEnd = findSkippedEnd(analysis, index);
      if (skippedEnd.isPresent()) {
        index = skippedEnd.get();
      } else {
        final char character = Character.toUpperCase(text.charAt(index));
        if (possibleCharacters.indexOf(character) >= 0) {
          number.append(character);
        }
        index++;
      }
    }
    return number.toString();
  }

  private static Optional<Integer> findSkippedEnd(final PageAnalysis analysis, final int index) {
    if (analysis.getText().charAt(index) != TagElement.TOKEN_START) {
      return Optional.empty();
    }
    return analysis.getComments().stream()
        .filter(comment -> comment.begin() == index)
        .map(Element::end)
        .findFirst()
        .or(() -> findReferenceEnd(analysis, index));
  }

  private static Optional<Integer> findReferenceEnd(final PageAnalysis analysis, final int index) {
    return analysis.getCompleteTags().stream()
        .filter(tag -> tag.startTag().begin() == index && isReference(tag.startTag()))
        .map(tag -> tag.endTag().end())
        .findFirst()
        .or(
            () ->
                analysis.getTags().stream()
                    .filter(tag -> tag.begin() == index && tag.kind() == TagKind.SELF_CLOSING)
                    .filter(IdentifierValues::isReference)
                    .map(Element::end)
                    .findFirst());
  }

  private static boolean isReference(final TagElement tag) {
    return tag.type().filter(WikiTagType.REF::equals).isPresent();
  }
}
