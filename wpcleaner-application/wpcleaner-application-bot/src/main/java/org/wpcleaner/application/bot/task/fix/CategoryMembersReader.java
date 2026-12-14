package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.lang.invoke.MethodHandles;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.wpcleaner.api.api.query.list.categorymembers.CategoryMember;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.application.bot.script.CategoryMembersSource;

public final class CategoryMembersReader {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

  private final SourcePageTitles sourcePageTitles;
  private final WikiReader wikiReader;

  public CategoryMembersReader(
      final SourcePageTitles sourcePageTitles, final WikiReader wikiReader) {
    this.sourcePageTitles = sourcePageTitles;
    this.wikiReader = wikiReader;
  }

  public List<SourcePage> read(final CategoryMembersSource source) throws InterruptedException {
    final List<SourcePage> pages = new ArrayList<>();
    final Set<String> visitedCategories = new HashSet<>();
    final Deque<CategoryLevel> categories = new ArrayDeque<>();
    for (final String category : source.categories()) {
      sourcePageTitles
          .normalize(category, CommonNamespaces.CATEGORY.id)
          .filter(title -> title.namespace() == CommonNamespaces.CATEGORY.id)
          .flatMap(sourcePageTitles::formatTitle)
          .ifPresentOrElse(
              title -> categories.add(new CategoryLevel(title, 0)),
              () -> LOGGER.warn("Invalid category {}", category));
    }
    while (!categories.isEmpty()) {
      final CategoryLevel category = categories.removeFirst();
      if (visitedCategories.add(category.title())) {
        final boolean withSubcategories = category.depth() < source.depth();
        for (final CategoryMember member :
            wikiReader.retrieveMembers(category.title(), withSubcategories)) {
          addMember(member, category, categories, pages);
        }
      }
    }
    return List.copyOf(pages);
  }

  private static void addMember(
      final CategoryMember member,
      final CategoryLevel category,
      final Deque<CategoryLevel> categories,
      final List<SourcePage> pages) {
    final String title = member.title();
    if (title == null) {
      return;
    }
    if (member.ns() == CommonNamespaces.CATEGORY.id) {
      categories.add(new CategoryLevel(title, category.depth() + 1));
    } else {
      pages.add(new SourcePage(member.ns(), title));
    }
  }

  private record CategoryLevel(String title, int depth) {}
}
