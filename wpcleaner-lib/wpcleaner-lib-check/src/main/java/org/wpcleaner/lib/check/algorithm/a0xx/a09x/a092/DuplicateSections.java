package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a092;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.category.CategoryElement;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.TableOfContentsEdit;
import org.wpcleaner.lib.check.algorithm.TitleReplacement;

record DuplicateSections(PageAnalysis analysis, List<TitleElement> titles) {

  private static final char LINK_END = ']';

  CheckError createError(
      final int index, final TitleElement firstTitle, final boolean duplicateOfPrevious) {
    final TitleElement title = titles.get(index);
    if (duplicateOfPrevious) {
      final TitleElement previous = titles.get(index - 1);
      final Optional<CheckError> deletion =
          createDeletion(title, previous, findNextTitleBegin(index))
              .or(() -> createDeletion(previous, title, title.begin()));
      if (deletion.isPresent()) {
        return deletion.get();
      }
    }
    return new CheckError(
        CheckAlgorithm092.ALGORITHM_NUMBER,
        title.begin(),
        title.end(),
        CheckErrorStatus.ERROR,
        List.of(new TableOfContentsEdit()),
        List.of(createRelatedArea(firstTitle, GT._T("First title"))));
  }

  private Optional<CheckError> createDeletion(
      final TitleElement deleted, final TitleElement kept, final int nextTitleBegin) {
    final String text = analysis.getText();
    final int sectionEnd = findSectionEnd(deleted.end(), nextTitleBegin);
    final String content = text.substring(deleted.end(), sectionEnd).trim();
    if (!text.startsWith(content, skipWhitespace(kept.end()))) {
      return Optional.empty();
    }
    return Optional.of(
        new CheckError(
            CheckAlgorithm092.ALGORITHM_NUMBER,
            deleted.begin(),
            sectionEnd,
            CheckErrorStatus.ERROR,
            List.of(new Replacement("", GT._T("Delete section"), isAutomatic(deleted, kept))),
            List.of(createRelatedArea(kept, GT._T("Kept title")))));
  }

  private boolean isAutomatic(final TitleElement deleted, final TitleElement kept) {
    return analysis.getPageTitle().namespace() == CommonNamespaces.MAIN.id
        && deleted.title().equals(kept.title())
        && TitleReplacement.isReliable(analysis, deleted)
        && TitleReplacement.isReliable(analysis, kept);
  }

  private int findNextTitleBegin(final int index) {
    return index + 1 < titles.size() ? titles.get(index + 1).begin() : analysis.getText().length();
  }

  private int findSectionEnd(final int contentBegin, final int nextTitleBegin) {
    final String text = analysis.getText();
    int sectionEnd = nextTitleBegin;
    int index = nextTitleBegin;
    while (index > contentBegin) {
      final char character = text.charAt(index - 1);
      if (Character.isWhitespace(character)) {
        index--;
      } else {
        final Optional<CategoryElement> category =
            character == LINK_END ? findCategoryEndingAt(index) : Optional.empty();
        if (category.isEmpty()) {
          return sectionEnd;
        }
        sectionEnd = category.get().begin();
        index = sectionEnd;
      }
    }
    return sectionEnd;
  }

  private Optional<CategoryElement> findCategoryEndingAt(final int index) {
    return analysis.getCategories().stream()
        .filter(category -> category.end() == index)
        .findFirst();
  }

  private int skipWhitespace(final int begin) {
    final String text = analysis.getText();
    int index = begin;
    while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
      index++;
    }
    return index;
  }

  private static RelatedArea createRelatedArea(final TitleElement title, final String label) {
    return new RelatedArea(title.begin(), title.end(), label);
  }
}
