package org.wpcleaner.api.repository.extensiontag;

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
public class ExtensionTagRepository implements LogoutHook {

  private final Map<WikiDefinition, List<ExtensionTag>> extensionTags = new ConcurrentHashMap<>();

  public void addExtensionTag(final WikiDefinition wiki, final ExtensionTag extensionTag) {
    extensionTags.merge(
        wiki,
        List.of(extensionTag),
        (wikiExtensionTags, _) ->
            wikiExtensionTags.stream()
                    .map(ExtensionTag::name)
                    .anyMatch(value -> Objects.equals(value, extensionTag.name()))
                ? wikiExtensionTags
                : Stream.concat(wikiExtensionTags.stream(), Stream.of(extensionTag))
                    .sorted(Comparator.comparing(ExtensionTag::name))
                    .toList());
  }

  public List<ExtensionTag> getExtensionTags(final WikiDefinition wiki) {
    return extensionTags.getOrDefault(wiki, List.of());
  }

  @Override
  public void logout(final ConnectedUser user) {
    extensionTags.clear();
  }
}
