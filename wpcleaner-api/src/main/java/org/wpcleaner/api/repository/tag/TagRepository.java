package org.wpcleaner.api.repository.tag;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.api.LogoutHook;
import org.wpcleaner.api.api.query.list.tags.Tag;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class TagRepository implements LogoutHook {

  private final Map<WikiDefinition, List<Tag>> tags = new ConcurrentHashMap<>();

  public void addTag(final WikiDefinition wiki, final Tag tag) {
    tags.merge(
        wiki,
        List.of(tag),
        (wikiTags, _) ->
            wikiTags.stream().map(Tag::name).anyMatch(name -> Objects.equals(name, tag.name()))
                ? wikiTags
                : Stream.concat(wikiTags.stream(), Stream.of(tag))
                    .sorted(Comparator.comparing(Tag::name))
                    .toList());
  }

  public void addTags(final WikiDefinition wiki, final Collection<Tag> newTags) {
    for (final Tag tag : newTags) {
      addTag(wiki, tag);
    }
  }

  public List<Tag> getTags(final WikiDefinition wiki) {
    return tags.getOrDefault(wiki, List.of());
  }

  public Optional<Tag> getSimilarTag(final WikiDefinition wiki, final String name) {
    return getTags(wiki).stream().filter(tag -> name.equalsIgnoreCase(tag.name())).findFirst();
  }

  @Override
  public void logout(final ConnectedUser user) {
    tags.clear();
  }
}
