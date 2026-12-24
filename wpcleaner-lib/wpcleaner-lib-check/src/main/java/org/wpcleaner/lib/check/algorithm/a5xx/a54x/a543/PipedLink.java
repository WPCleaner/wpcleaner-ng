package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a543;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.lib.check.Replacement;

record PipedLink(
    String text, ExternalLinkElement link, int textBegin, int pipe, List<Element> pipeHolders) {

  private static final char PIPE = '|';
  private static final char CLOSE = ']';
  private static final char PARAMETER_SEPARATOR = '&';
  private static final String ENCODED_PIPE = "%7C";
  private static final String SPACE = " ";

  static Optional<PipedLink> find(
      final String text, final ExternalLinkElement link, final List<Element> pipeHolders) {
    final String linkText = link.text();
    final int textBegin = link.end() - 1 - (linkText == null ? 0 : linkText.length());
    return IntStream.range(link.begin() + 1, textBegin)
        .filter(index -> isPipeOutside(text, index, pipeHolders))
        .boxed()
        .findFirst()
        .or(
            () ->
                text.charAt(textBegin) == PIPE ? Optional.of(textBegin) : Optional.<Integer>empty())
        .map(pipe -> new PipedLink(text, link, textBegin, pipe, pipeHolders));
  }

  List<Replacement> replacements(final boolean automaticAllowed) {
    if (isSeparator()) {
      return List.of(replacePipes(automaticAllowed));
    }
    final List<Replacement> replacements = new ArrayList<>();
    removeRepeatedWord().ifPresent(replacements::add);
    if (isLikelyPartOfUrl()) {
      replacements.add(encodePipes());
      replacements.add(replacePipes(false));
    } else {
      replacements.add(replacePipes(false));
      replacements.add(encodePipes());
    }
    return replacements;
  }

  private boolean isSeparator() {
    final int next = afterPipes();
    return pipe >= textBegin || next == textBegin || Character.isWhitespace(text.charAt(next));
  }

  private boolean isLikelyPartOfUrl() {
    return IntStream.range(afterPipes(), textBegin)
        .anyMatch(
            index ->
                text.charAt(index) == PARAMETER_SEPARATOR
                    || isPipeOutside(text, index, pipeHolders));
  }

  private int afterPipes() {
    int index = pipe;
    while (text.charAt(index) == PIPE) {
      index++;
    }
    return index;
  }

  private Replacement replacePipes(final boolean automatic) {
    final String before = text.substring(link.begin(), pipe).stripTrailing();
    final String after = text.substring(afterPipes(), link.end()).stripLeading();
    final String separator = after.charAt(0) == CLOSE ? "" : SPACE;
    return new Replacement(before + separator + after, automatic);
  }

  private Optional<Replacement> removeRepeatedWord() {
    final int wordBegin = afterPipes();
    int wordEnd = wordBegin;
    while (Character.isLetterOrDigit(text.charAt(wordEnd))) {
      wordEnd++;
    }
    final String word = text.substring(wordBegin, wordEnd);
    if (word.isEmpty()
        || !text.startsWith(word, textBegin)
        || Character.isLetterOrDigit(text.charAt(textBegin + word.length()))) {
      return Optional.empty();
    }
    return Optional.of(
        new Replacement(
            text.substring(link.begin(), pipe) + SPACE + text.substring(textBegin, link.end()),
            false));
  }

  private Replacement encodePipes() {
    final StringBuilder encoded = new StringBuilder();
    for (int index = link.begin(); index < link.end(); index++) {
      if (index < textBegin && isPipeOutside(text, index, pipeHolders)) {
        encoded.append(ENCODED_PIPE);
      } else {
        encoded.append(text.charAt(index));
      }
    }
    return new Replacement(encoded.toString(), false);
  }

  private static boolean isPipeOutside(
      final String text, final int index, final List<Element> elements) {
    return text.charAt(index) == PIPE
        && elements.stream()
            .noneMatch(element -> element.begin() <= index && index < element.end());
  }
}
