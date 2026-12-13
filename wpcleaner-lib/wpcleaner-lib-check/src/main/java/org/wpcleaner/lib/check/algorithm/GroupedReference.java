package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Objects;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;

public record GroupedReference(String group, Element element) {

  public static final String DEFAULT_GROUP = "";
  private static final String GROUP = "group";

  public static Stream<GroupedReference> ofTags(
      final PageAnalysis analysis, final WikiTagType tagType) {
    final String name = tagType.getNormalizedName();
    return Stream.concat(
        analysis.getCompleteTags().stream()
            .filter(tag -> name.equals(tag.startTag().normalizedName()))
            .map(tag -> new GroupedReference(findGroup(tag.startTag()), tag)),
        analysis.getTags().stream()
            .filter(tag -> tag.kind() == TagKind.SELF_CLOSING)
            .filter(tag -> name.equals(tag.normalizedName()))
            .map(tag -> new GroupedReference(findGroup(tag), tag)));
  }

  public static String findGroup(final TagElement tag) {
    return tag.attributes().stream()
        .filter(attribute -> GROUP.equalsIgnoreCase(attribute.name()))
        .map(TagAttribute::value)
        .filter(Objects::nonNull)
        .map(String::trim)
        .findFirst()
        .orElse(DEFAULT_GROUP);
  }
}
