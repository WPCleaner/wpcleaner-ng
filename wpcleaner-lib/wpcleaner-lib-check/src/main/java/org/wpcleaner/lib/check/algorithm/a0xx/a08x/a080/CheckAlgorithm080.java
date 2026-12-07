package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a080;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;

@Component
public class CheckAlgorithm080 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 80;
  private static final char OPEN = '[';
  private static final char CLOSE = ']';
  private static final char NEW_LINE = '\n';
  private static final Pattern LINE_BREAK = Pattern.compile("\\s*\\n\\s*");

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final List<CompleteTagElement> refs =
        analysis.getCompleteTags().stream()
            .filter(
                tag -> WikiTagType.REF.getNormalizedName().equals(tag.startTag().normalizedName()))
            .toList();
    final List<Element> skippedElements =
        Stream.of(analysis.getInternalLinks(), analysis.getImages(), analysis.getTemplates())
            .flatMap(List::stream)
            .map(Element.class::cast)
            .toList();
    final Set<Integer> externalLinkBegins =
        analysis.getExternalLinks().stream()
            .map(ExternalLinkElement::begin)
            .collect(Collectors.toUnmodifiableSet());
    return analysis.getExternalLinks().stream()
        .filter(link -> !link.bracketed() && link.begin() > 0)
        .filter(link -> text.charAt(link.begin() - 1) == OPEN)
        .flatMap(
            link ->
                analyzeLink(
                    text,
                    link,
                    findSearchEnd(text, refs, link),
                    skippedElements,
                    externalLinkBegins)
                    .stream())
        .toList();
  }

  private static int findSearchEnd(
      final String text, final List<CompleteTagElement> refs, final ExternalLinkElement link) {
    return refs.stream()
        .filter(link::isInside)
        .findFirst()
        .map(ref -> ref.endTag().begin())
        .orElse(text.length());
  }

  private static Optional<CheckError> analyzeLink(
      final String text,
      final ExternalLinkElement link,
      final int searchEnd,
      final List<Element> skippedElements,
      final Set<Integer> externalLinkBegins) {
    final DescriptionScan scan =
        scanDescription(text, link, searchEnd, skippedElements, externalLinkBegins);
    if (!scan.hasLineBreak() && (scan.closed() || !scan.bounded())) {
      return Optional.empty();
    }
    final int begin = link.begin() - 1;
    final int newLine = scan.hasLineBreak() ? trimEnd(text, link.end(), scan.firstNewLine()) : -1;
    final List<String> replacements = new ArrayList<>();
    final int end;
    if (scan.bounded()) {
      final int descriptionEnd = trimEnd(text, link.end(), scan.stop());
      end = scan.closed() ? scan.stop() + 1 : descriptionEnd;
      replacements.add(joinLines(text, begin, link.end(), descriptionEnd));
    } else {
      end = newLine;
    }
    if (scan.hasLineBreak()) {
      replacements.add(text.substring(begin, newLine) + CLOSE + text.substring(newLine, end));
    }
    final List<Suggestion> suggestions =
        replacements.stream()
            .distinct()
            .<Suggestion>map(replacement -> new Replacement(replacement, false))
            .toList();
    return Optional.of(new CheckError(ALGORITHM_NUMBER, begin, end, suggestions));
  }

  private static DescriptionScan scanDescription(
      final String text,
      final ExternalLinkElement link,
      final int searchEnd,
      final List<Element> skippedElements,
      final Set<Integer> externalLinkBegins) {
    int index = link.end();
    int firstNewLine = -1;
    while (index < searchEnd
        && text.charAt(index) != CLOSE
        && !externalLinkBegins.contains(index)) {
      if (firstNewLine < 0 && text.charAt(index) == NEW_LINE) {
        firstNewLine = index;
      }
      index = Math.min(skipElement(skippedElements, index), searchEnd);
    }
    final boolean closed = index < searchEnd && text.charAt(index) == CLOSE;
    return new DescriptionScan(index, firstNewLine, closed, index < text.length());
  }

  private static int skipElement(final List<Element> skippedElements, final int index) {
    return skippedElements.stream()
        .filter(element -> element.begin() == index)
        .mapToInt(Element::end)
        .max()
        .orElse(index + 1);
  }

  private static int trimEnd(final String text, final int begin, final int end) {
    int trimmed = end;
    while (trimmed > begin && Character.isWhitespace(text.charAt(trimmed - 1))) {
      trimmed--;
    }
    return trimmed;
  }

  private static String joinLines(
      final String text, final int begin, final int linkEnd, final int descriptionEnd) {
    final String description =
        LINE_BREAK.matcher(text.substring(linkEnd, descriptionEnd)).replaceAll(" ").strip();
    return text.substring(begin, linkEnd)
        + (description.isEmpty() ? "" : " " + description)
        + CLOSE;
  }
}
