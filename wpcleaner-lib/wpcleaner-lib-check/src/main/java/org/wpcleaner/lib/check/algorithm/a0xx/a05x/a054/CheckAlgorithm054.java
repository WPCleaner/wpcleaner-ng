package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a054;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.listitem.ListItemElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm054 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 54;
  private static final char BULLET = '*';
  private static final String LINK_END = "]]";
  private static final String EXTERNAL_LINK_END = "]";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(GlobalFix.firstReplacements(GT._T("Remove breaks in list"), this::analyze));
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final Map<Integer, TagElement> breaks =
        analysis.getTags().stream()
            .filter(tag -> tag.type().filter(HtmlTagType.BR::equals).isPresent())
            .collect(Collectors.toMap(TagElement::end, tag -> tag));
    if (breaks.isEmpty()) {
      return List.of();
    }
    final TrailingBreaks trailingBreaks =
        new TrailingBreaks(analysis.getText(), breaks, findLinkEnds(analysis));
    return analysis.getListItems().stream()
        .filter(item -> item.prefix().charAt(0) == BULLET)
        .map(trailingBreaks::find)
        .flatMap(Optional::stream)
        .toList();
  }

  private static Map<Integer, LinkEnd> findLinkEnds(final PageAnalysis analysis) {
    return Stream.of(
            analysis.getInternalLinks().stream()
                .map(link -> new LinkEnd(link.begin(), link.end(), LINK_END, false)),
            analysis.getImages().stream()
                .map(image -> new LinkEnd(image.begin(), image.end(), LINK_END, true)),
            analysis.getInterwikiLinks().stream()
                .map(link -> new LinkEnd(link.begin(), link.end(), LINK_END, false)),
            analysis.getExternalLinks().stream()
                .filter(ExternalLinkElement::bracketed)
                .map(link -> new LinkEnd(link.begin(), link.end(), EXTERNAL_LINK_END, false)))
        .flatMap(stream -> stream)
        .collect(Collectors.toMap(LinkEnd::end, linkEnd -> linkEnd, (first, second) -> first));
  }

  private record LinkEnd(int begin, int end, String token, boolean image) {

    private int tokenBegin() {
      return end - token.length();
    }
  }

  private record TrailingBreaks(
      String text, Map<Integer, TagElement> breaks, Map<Integer, LinkEnd> linkEnds) {

    private Optional<CheckError> find(final ListItemElement item) {
      final int contentBegin = item.begin() + item.prefix().length();
      final StringBuilder suffix = new StringBuilder();
      String replacement = "";
      int errorBegin = -1;
      boolean breakFound = false;
      boolean imageFound = false;
      boolean attributesFound = false;
      int index = skipWhitespace(contentBegin, item.end());
      while (true) {
        final TagElement lineBreak = breaks.get(index);
        final LinkEnd linkEnd = linkEnds.get(index);
        if (lineBreak != null) {
          breakFound |= !imageFound;
          attributesFound |= !lineBreak.attributes().isEmpty();
          errorBegin = lineBreak.begin();
          replacement = suffix.toString();
          index = lineBreak.begin();
        } else if (linkEnd != null && linkEnd.begin() >= contentBegin) {
          suffix.insert(0, linkEnd.token());
          imageFound |= linkEnd.image();
          index = linkEnd.tokenBegin();
        } else {
          break;
        }
        index = skipWhitespace(contentBegin, index);
      }
      if (!breakFound) {
        return Optional.empty();
      }
      return Optional.of(
          new CheckError(
              ALGORITHM_NUMBER,
              errorBegin,
              item.end(),
              List.of(new Replacement(replacement, !attributesFound && replacement.isEmpty()))));
    }

    private int skipWhitespace(final int begin, final int end) {
      int index = end;
      while (index > begin && Character.isWhitespace(text.charAt(index - 1))) {
        index--;
      }
      return index;
    }
  }
}
