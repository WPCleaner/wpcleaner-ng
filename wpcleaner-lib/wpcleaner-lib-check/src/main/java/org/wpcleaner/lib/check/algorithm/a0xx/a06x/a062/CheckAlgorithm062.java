package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a062;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.TextExclusions;

@Component
public class CheckAlgorithm062 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 62;
  private static final String PREFIX = "www.";
  private static final String PROTOCOL = "http://";
  private static final String PROTOCOL_SEPARATOR = "//";
  private static final String URL_CHARACTERS = "/_-.";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final TextExclusions exclusions = TextExclusions.of(analysis);
    final List<Integer> parameterValueBegins = findParameterValueBegins(analysis);
    return analysis.getCompleteTags().stream()
        .filter(CheckAlgorithm062::isReference)
        .flatMapToInt(ref -> findPrefixes(text, ref.startTag().end(), ref.endTag().begin()))
        .filter(index -> !exclusions.contains(index))
        .filter(index -> !isInExternalLink(analysis.getExternalLinks(), index))
        .filter(index -> !parameterValueBegins.contains(index))
        .filter(index -> !isAfterProtocol(text, index))
        .mapToObj(CheckAlgorithm062::createError)
        .toList();
  }

  private static boolean isReference(final CompleteTagElement tag) {
    return WikiTagType.REF.getNormalizedName().equals(tag.startTag().normalizedName());
  }

  private static IntStream findPrefixes(
      final String text, final int contentBegin, final int contentEnd) {
    return IntStream.range(contentBegin, Math.max(contentBegin, contentEnd - PREFIX.length()))
        .filter(index -> text.startsWith(PREFIX, index))
        .filter(index -> Character.isLetterOrDigit(text.charAt(index + PREFIX.length())));
  }

  private static List<Integer> findParameterValueBegins(final PageAnalysis analysis) {
    final String text = analysis.getText();
    return analysis.getTemplates().stream()
        .flatMap(template -> template.parameters().stream())
        .map(parameter -> skipWhitespace(text, valueBegin(parameter), parameter.end()))
        .toList();
  }

  private static int valueBegin(final TemplateParameter parameter) {
    return parameter.end() - parameter.value().length();
  }

  private static int skipWhitespace(final String text, final int begin, final int end) {
    int index = begin;
    while (index < end && Character.isWhitespace(text.charAt(index))) {
      index++;
    }
    return index;
  }

  private static boolean isInExternalLink(final List<ExternalLinkElement> links, final int index) {
    return links.stream().anyMatch(link -> link.begin() <= index && index < link.end());
  }

  private static boolean isAfterProtocol(final String text, final int index) {
    int begin = index;
    while (begin > 0 && isUrlCharacter(text.charAt(begin - 1))) {
      begin--;
    }
    return text.substring(begin, index).contains(PROTOCOL_SEPARATOR);
  }

  private static boolean isUrlCharacter(final char character) {
    return Character.isLetterOrDigit(character) || URL_CHARACTERS.indexOf(character) >= 0;
  }

  private static CheckError createError(final int index) {
    return new CheckError(
        ALGORITHM_NUMBER,
        index,
        index + PREFIX.length(),
        List.of(new Replacement(PROTOCOL + PREFIX, false), new Replacement("", false)));
  }
}
