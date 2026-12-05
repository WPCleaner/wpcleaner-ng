package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a058;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.title.TitleElement;

final class TitleLowerCase {

  private static final String INTERNAL_LINK_END = "]]";
  private static final String EXTERNAL_LINK_END = "]";

  private final String text;
  private final List<Element> keptAreas = new ArrayList<>();
  private final List<Element> hiddenAreas = new ArrayList<>();

  TitleLowerCase(final PageAnalysis analysis) {
    this.text = analysis.getText();
    keptAreas.addAll(analysis.getTemplates());
    keptAreas.addAll(analysis.getFunctions());
    keptAreas.addAll(analysis.getParameters());
    keptAreas.addAll(analysis.getImages());
    keptAreas.addAll(analysis.getMagicLinks());
    analysis.getCompleteTags().stream()
        .filter(tag -> tag.startTag().type().map(type -> !type.hasWikiContent()).orElse(false))
        .forEach(keptAreas::add);
    hiddenAreas.addAll(analysis.getComments());
    hiddenAreas.addAll(analysis.getTags());
    hiddenAreas.addAll(analysis.getBehaviorSwitches());
    hiddenAreas.addAll(analysis.getCategories());
    hiddenAreas.addAll(analysis.getLanguageLinks());
    analysis.getInternalLinks().forEach(link -> addLink(link, link.text(), INTERNAL_LINK_END));
    analysis.getInterwikiLinks().forEach(link -> addLink(link, link.text(), INTERNAL_LINK_END));
    analysis.getExternalLinks().stream()
        .filter(ExternalLinkElement::bracketed)
        .forEach(link -> addLink(link, link.text(), EXTERNAL_LINK_END));
    analysis.getExternalLinks().stream().filter(link -> !link.bracketed()).forEach(keptAreas::add);
  }

  private void addLink(final Element link, @Nullable final String linkText, final String linkEnd) {
    final String linkTextWithEnd = linkText + linkEnd;
    if (linkText == null || !text.substring(link.begin(), link.end()).endsWith(linkTextWithEnd)) {
      keptAreas.add(link);
      return;
    }
    hiddenAreas.add(new Area(link.begin(), link.end() - linkTextWithEnd.length()));
  }

  String visibleText(final TitleElement title) {
    final int titleBegin = titleBegin(title);
    final List<Element> titleHiddenAreas = overlapping(hiddenAreas, titleBegin, title);
    final StringBuilder visibleText = new StringBuilder();
    for (int index = 0; index < title.title().length(); index++) {
      if (!isIn(titleHiddenAreas, titleBegin + index)) {
        visibleText.append(title.title().charAt(index));
      }
    }
    return visibleText.toString();
  }

  String lowerCase(final TitleElement title) {
    final int titleBegin = titleBegin(title);
    final List<Element> titleHiddenAreas = overlapping(hiddenAreas, titleBegin, title);
    final List<Element> titleKeptAreas = overlapping(keptAreas, titleBegin, title);
    final StringBuilder fixedTitle = new StringBuilder(title.title());
    boolean firstCharacterFound = false;
    for (int index = 0; index < fixedTitle.length(); index++) {
      final int position = titleBegin + index;
      final char character = fixedTitle.charAt(index);
      if (isIn(titleHiddenAreas, position)) {
        continue;
      }
      if (!firstCharacterFound && Character.isLetterOrDigit(character)) {
        firstCharacterFound = true;
      } else if (!isIn(titleKeptAreas, position)) {
        fixedTitle.setCharAt(index, Character.toLowerCase(character));
      }
    }
    return fixedTitle.toString();
  }

  private int titleBegin(final TitleElement title) {
    return text.indexOf(title.title(), title.begin() + title.level());
  }

  private static List<Element> overlapping(
      final Collection<Element> areas, final int titleBegin, final TitleElement title) {
    final int titleEnd = titleBegin + title.title().length();
    return areas.stream()
        .filter(area -> area.begin() < titleEnd && titleBegin < area.end())
        .toList();
  }

  private static boolean isIn(final Collection<Element> areas, final int position) {
    return areas.stream().anyMatch(area -> area.begin() <= position && position < area.end());
  }

  private record Area(int begin, int end) implements Element {}
}
