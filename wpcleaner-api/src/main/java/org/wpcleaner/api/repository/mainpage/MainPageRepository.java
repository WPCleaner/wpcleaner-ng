package org.wpcleaner.api.repository.mainpage;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class MainPageRepository implements LogoutHook {

  private final Map<WikiDefinition, String> mainPages = new ConcurrentHashMap<>();

  public void setMainPage(final WikiDefinition wiki, final String mainPage) {
    mainPages.put(wiki, mainPage);
  }

  public Optional<String> getMainPage(final WikiDefinition wiki) {
    return Optional.ofNullable(mainPages.get(wiki));
  }

  @Override
  public void logout(final ConnectedUser user) {
    mainPages.clear();
  }
}
