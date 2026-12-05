package org.wpcleaner.api.repository.specialpage;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class SpecialPageRepository implements LogoutHook {

  private final Map<WikiDefinition, List<SpecialPage>> specialPages = new ConcurrentHashMap<>();

  public void addSpecialPage(final WikiDefinition wiki, final SpecialPage specialPage) {
    specialPages.merge(
        wiki,
        List.of(specialPage),
        (wikiSpecialPages, _) ->
            Stream.concat(
                    wikiSpecialPages.stream()
                        .filter(known -> !known.realName().equals(specialPage.realName())),
                    Stream.of(specialPage))
                .toList());
  }

  public Optional<SpecialPage> findSpecialPage(final WikiDefinition wiki, final String name) {
    return specialPages.getOrDefault(wiki, List.of()).stream()
        .filter(specialPage -> specialPage.hasName(name))
        .findFirst();
  }

  @Override
  public void logout(final ConnectedUser user) {
    specialPages.clear();
  }
}
