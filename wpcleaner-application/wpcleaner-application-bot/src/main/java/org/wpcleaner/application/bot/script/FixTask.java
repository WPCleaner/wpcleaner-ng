package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

public record FixTask(
    @Nullable Set<Integer> namespaces,
    List<PageSource> sources,
    FixChanges changes,
    String comment,
    boolean simulate)
    implements BotTask {

  public static final String TYPE = "fix";

  public FixTask {
    sources = List.copyOf(sources);
  }

  @JsonCreator
  public static FixTask create(
      @JsonProperty("namespaces") @Nullable final Set<Integer> namespaces,
      @JsonProperty("sources") @Nullable final List<PageSource> sources,
      @JsonProperty("changes") @Nullable final FixChanges changes,
      @JsonProperty("comment") @Nullable final String comment,
      @JsonProperty("simulate") @Nullable final Boolean simulate) {
    return new FixTask(
        namespaces == null ? null : Set.copyOf(namespaces),
        Objects.requireNonNull(sources, "Missing sources in fix task"),
        Objects.requireNonNull(changes, "Missing changes in fix task"),
        Objects.requireNonNull(comment, "Missing comment in fix task"),
        Boolean.TRUE.equals(simulate));
  }

  @Override
  public Set<Integer> algorithms() {
    return Stream.concat(
            changes.algorithms().stream(),
            Stream.concat(
                changes.additionalAlgorithms().stream(), checkWikiListedAlgorithms().stream()))
        .collect(Collectors.toUnmodifiableSet());
  }

  @Override
  public Set<Integer> checkWikiListedAlgorithms() {
    return sources.stream()
        .flatMap(
            source ->
                source instanceof final CheckWikiSource checkWiki
                    ? checkWiki.algorithms().stream()
                    : Stream.empty())
        .collect(Collectors.toUnmodifiableSet());
  }

  public boolean acceptsNamespace(final int namespace) {
    return namespaces == null || namespaces.contains(namespace);
  }
}
