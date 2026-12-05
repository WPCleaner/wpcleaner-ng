package org.wpcleaner.api.repository.linter;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class LinterCategoryRepository implements LogoutHook {

  private final Map<WikiDefinition, List<LinterCategory>> categories = new ConcurrentHashMap<>();

  public void setCategories(final WikiDefinition wiki, final List<LinterCategory> wikiCategories) {
    categories.put(wiki, List.copyOf(wikiCategories));
  }

  public void setLabels(final WikiDefinition wiki, final Map<String, String> labels) {
    categories.computeIfPresent(
        wiki,
        (_, wikiCategories) ->
            wikiCategories.stream()
                .map(category -> category.withLabel(labels.get(category.name())))
                .toList());
  }

  public List<LinterCategory> getCategories(final WikiDefinition wiki) {
    return categories.getOrDefault(wiki, List.of());
  }

  public boolean hasCategories(final WikiDefinition wiki) {
    return !categories.getOrDefault(wiki, List.of()).isEmpty();
  }

  public Optional<LinterCategory> findCategory(final WikiDefinition wiki, final String name) {
    return categories.getOrDefault(wiki, List.of()).stream()
        .filter(category -> category.name().equals(name))
        .findFirst();
  }

  @Override
  public void logout(final ConnectedUser user) {
    categories.clear();
  }
}
