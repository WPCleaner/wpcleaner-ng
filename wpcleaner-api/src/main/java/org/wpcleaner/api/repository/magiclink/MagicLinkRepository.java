package org.wpcleaner.api.repository.magiclink;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class MagicLinkRepository implements LogoutHook {

  private final Map<WikiDefinition, Set<MagicLinkType>> magicLinks = new ConcurrentHashMap<>();

  public void enableMagicLink(final WikiDefinition wiki, final MagicLinkType magicLink) {
    magicLinks.merge(
        wiki,
        Set.of(magicLink),
        (wikiMagicLinks, newMagicLinks) ->
            Stream.concat(wikiMagicLinks.stream(), newMagicLinks.stream())
                .collect(Collectors.toUnmodifiableSet()));
  }

  public Set<MagicLinkType> getMagicLinks(final WikiDefinition wiki) {
    return magicLinks.getOrDefault(wiki, Set.of());
  }

  @Override
  public void logout(final ConnectedUser user) {
    magicLinks.clear();
  }
}
