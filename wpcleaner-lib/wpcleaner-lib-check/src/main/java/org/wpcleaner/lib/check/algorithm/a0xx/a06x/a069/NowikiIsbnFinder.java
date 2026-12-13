package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a069;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierSuggestions;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplate;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnElement;
import org.wpcleaner.lib.check.algorithm.identifier.isbn.IsbnValues;

final class NowikiIsbnFinder {

  private static final List<String> EXTEND_BEFORE = List.of("<nowiki>", "<small>", "(");
  private static final List<String> EXTEND_AFTER = List.of("</nowiki>", "</small>", ")");

  private final PageAnalysis analysis;
  private final String text;
  private final List<SuggestedIdentifierTemplate> suggestedTemplates;

  NowikiIsbnFinder(
      final PageAnalysis analysis, final List<SuggestedIdentifierTemplate> suggestedTemplates) {
    this.analysis = analysis;
    this.text = analysis.getText();
    this.suggestedTemplates = List.copyOf(suggestedTemplates);
  }

  List<CheckError> find(final int algorithm) {
    final List<CheckError> errors = new ArrayList<>();
    for (final CompleteTagElement nowiki : analysis.getCompleteTags()) {
      if (nowiki.startTag().type().filter(WikiTagType.NOWIKI::equals).isPresent()) {
        errors.addAll(find(nowiki, algorithm));
      }
    }
    return List.copyOf(errors);
  }

  private List<CheckError> find(final CompleteTagElement nowiki, final int algorithm) {
    final List<CheckError> errors = new ArrayList<>();
    final int contentBegin = nowiki.startTag().end();
    final int contentEnd = nowiki.endTag().begin();
    int index = contentBegin;
    while (index < contentEnd) {
      if (text.startsWith(IsbnValues.PREFIX, index)) {
        final int separatorBegin = index + IsbnValues.PREFIX.length();
        final int valueBegin = skip(separatorBegin, contentEnd, IsbnElement.EXTRA_CHARACTERS);
        final int valueEnd = findValueEnd(valueBegin, contentEnd);
        if ((valueBegin > separatorBegin || isGluedValue(valueBegin, contentEnd))
            && valueEnd > valueBegin) {
          errors.add(createError(nowiki, index, valueBegin, valueEnd, algorithm));
          index = valueEnd;
        } else {
          index = separatorBegin;
        }
      } else {
        index++;
      }
    }
    return List.copyOf(errors);
  }

  private boolean isGluedValue(final int valueBegin, final int contentEnd) {
    return valueBegin < contentEnd && Character.isDigit(text.charAt(valueBegin));
  }

  private int findValueEnd(final int valueBegin, final int contentEnd) {
    int valueEnd = valueBegin;
    boolean found = true;
    while (found) {
      final int charactersBegin = skip(valueEnd, contentEnd, IsbnElement.EXTRA_CHARACTERS);
      final int charactersEnd = skip(charactersBegin, contentEnd, IsbnElement.POSSIBLE_CHARACTERS);
      found = charactersEnd > charactersBegin;
      if (found) {
        valueEnd = charactersEnd;
      }
    }
    return valueEnd;
  }

  private int skip(final int begin, final int end, final String characters) {
    int index = begin;
    while (index < end && characters.indexOf(text.charAt(index)) >= 0) {
      index++;
    }
    return index;
  }

  private CheckError createError(
      final CompleteTagElement nowiki,
      final int isbnBegin,
      final int valueBegin,
      final int valueEnd,
      final int algorithm) {
    final int begin = extendBefore(isbnBegin);
    final int end = extendAfter(valueEnd);
    final List<Replacement> replacements = new ArrayList<>();
    if (begin <= nowiki.begin() && end >= nowiki.end()) {
      final String separatedText =
          valueBegin > isbnBegin + IsbnValues.PREFIX.length()
              ? text.substring(isbnBegin, valueEnd)
              : IsbnValues.PREFIX_WITH_SPACE + text.substring(valueBegin, valueEnd);
      replacements.add(new Replacement(separatedText, false));
      for (final SuggestedIdentifierTemplate suggestedTemplate : suggestedTemplates) {
        replacements.add(
            new Replacement(suggestedTemplate.build(text.substring(valueBegin, valueEnd)), false));
      }
    }
    return new CheckError(algorithm, begin, end, IdentifierSuggestions.distinct(replacements));
  }

  private int extendBefore(final int initialBegin) {
    int begin = initialBegin;
    boolean extended = true;
    while (extended) {
      extended = false;
      for (final String before : EXTEND_BEFORE) {
        if (begin >= before.length() && text.startsWith(before, begin - before.length())) {
          begin -= before.length();
          extended = true;
        }
      }
    }
    return begin;
  }

  private int extendAfter(final int initialEnd) {
    int end = initialEnd;
    boolean extended = true;
    while (extended) {
      extended = false;
      for (final String after : EXTEND_AFTER) {
        if (text.startsWith(after, end)) {
          end += after.length();
          extended = true;
        }
      }
    }
    return end;
  }
}
