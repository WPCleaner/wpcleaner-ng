package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a104;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;

final class RefNameContents {

  private static final String REF = WikiTagType.REF.getNormalizedName();
  private static final String NAME = "name";

  private final PageAnalysis analysis;
  private @Nullable Map<String, Set<String>> contentsByName;

  RefNameContents(final PageAnalysis analysis) {
    this.analysis = analysis;
  }

  boolean canRename(final String currentName, final String newName) {
    final Map<String, Set<String>> contents = getContentsByName();
    final Set<String> newNameContents = contents.get(newName.trim());
    return newNameContents == null
        || (newNameContents.size() <= 1
            && newNameContents.equals(contents.getOrDefault(currentName.trim(), Set.of())));
  }

  private Map<String, Set<String>> getContentsByName() {
    if (contentsByName == null) {
      contentsByName = collectContentsByName();
    }
    return contentsByName;
  }

  private Map<String, Set<String>> collectContentsByName() {
    final Map<TagElement, CompleteTagElement> completeRefs =
        analysis.getCompleteTags().stream()
            .filter(tag -> REF.equals(tag.startTag().normalizedName()))
            .collect(Collectors.toMap(CompleteTagElement::startTag, Function.identity()));
    final Map<String, Set<String>> contents = new HashMap<>();
    analysis.getTags().stream()
        .filter(tag -> REF.equals(tag.normalizedName()) && tag.kind() != TagKind.END)
        .forEach(
            tag ->
                findName(tag)
                    .ifPresent(
                        name -> {
                          final Set<String> nameContents =
                              contents.computeIfAbsent(name, ignored -> new HashSet<>());
                          findContent(completeRefs.get(tag)).ifPresent(nameContents::add);
                        }));
    return contents;
  }

  private static Optional<String> findName(final TagElement tag) {
    return tag.attributes().stream()
        .filter(attribute -> NAME.equalsIgnoreCase(attribute.name()))
        .findFirst()
        .map(TagAttribute::value)
        .map(String::trim)
        .filter(name -> !name.isEmpty());
  }

  private Optional<String> findContent(@Nullable final CompleteTagElement completeRef) {
    return Optional.ofNullable(completeRef)
        .map(ref -> analysis.getText().substring(ref.startTag().end(), ref.endTag().begin()).trim())
        .filter(content -> !content.isEmpty());
  }
}
