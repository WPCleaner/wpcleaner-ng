package org.wpcleaner.api.repository.linktrail;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class LinkTrailRepository implements LogoutHook {

  private final Map<WikiDefinition, LinkTrail> linkTrails = new ConcurrentHashMap<>();

  public void setLinkTrail(final WikiDefinition wiki, final LinkTrail linkTrail) {
    linkTrails.put(wiki, linkTrail);
  }

  public LinkTrail getLinkTrail(final WikiDefinition wiki) {
    return linkTrails.getOrDefault(wiki, LinkTrail.LETTERS);
  }

  @Override
  public void logout(final ConnectedUser user) {
    linkTrails.clear();
  }
}
