package org.wpcleaner.api.repository.mainpage;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class MainPageRepository implements LogoutHook {

  private final Map<WikiDefinition, String> mainPages = new HashMap<>();
  private final Lock mainPagesLock = new ReentrantLock();

  public void setMainPage(final WikiDefinition wiki, final String mainPage) {
    mainPagesLock.lock();
    try {
      mainPages.put(wiki, mainPage);
    } finally {
      mainPagesLock.unlock();
    }
  }

  public Optional<String> getMainPage(final WikiDefinition wiki) {
    mainPagesLock.lock();
    try {
      return Optional.ofNullable(mainPages.get(wiki));
    } finally {
      mainPagesLock.unlock();
    }
  }

  @Override
  public void logout(final ConnectedUser user) {
    mainPagesLock.lock();
    try {
      mainPages.clear();
    } finally {
      mainPagesLock.unlock();
    }
  }
}
