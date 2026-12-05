package org.wpcleaner.api.repository.interwiki;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class InterwikiRepository implements LogoutHook {

  private final Map<WikiDefinition, List<Interwiki>> interwikis = new ConcurrentHashMap<>();

  public void addInterwiki(final WikiDefinition wiki, final Interwiki interwiki) {
    interwikis.merge(
        wiki,
        List.of(interwiki),
        (wikiInterwikis, _) ->
            wikiInterwikis.stream()
                    .map(Interwiki::prefix)
                    .anyMatch(prefix -> Objects.equals(prefix, interwiki.prefix()))
                ? wikiInterwikis
                : Stream.concat(wikiInterwikis.stream(), Stream.of(interwiki))
                    .sorted(Comparator.comparing(Interwiki::prefix))
                    .toList());
  }

  public List<Interwiki> getInterwikis(final WikiDefinition wiki) {
    return interwikis.getOrDefault(wiki, List.of());
  }

  @Override
  public void logout(final ConnectedUser user) {
    interwikis.clear();
  }
}
