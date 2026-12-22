package org.wpcleaner.api.repository.cache;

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
public class WikiCacheRepository implements LogoutHook {

  private final Map<WikiDefinition, Map<WikiCacheKey<?>, Object>> caches =
      new ConcurrentHashMap<>();

  @SuppressWarnings("unchecked")
  public <T> T getCached(final WikiDefinition wiki, final WikiCacheKey<T> key) {
    final Map<WikiCacheKey<?>, Object> cache =
        caches.computeIfAbsent(wiki, _ -> new ConcurrentHashMap<>());
    final Object cached = cache.get(key);
    if (cached != null) {
      return (T) cached;
    }
    final T computed = key.compute(wiki);
    final Object previous = cache.putIfAbsent(key, computed);
    return previous == null ? computed : (T) previous;
  }

  public void clear(final WikiDefinition wiki) {
    caches.remove(wiki);
  }

  @Override
  public void logout(final ConnectedUser user) {
    caches.clear();
  }
}
