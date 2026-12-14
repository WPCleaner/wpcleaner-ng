package org.wpcleaner.lib.check.algorithm;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;

public record GroupedReference(String group, Element element, TagElement startTag) {

  public static final String DEFAULT_GROUP = "";
  private static final String GROUP = "group";

  public static Stream<GroupedReference> ofTags(
      final PageAnalysis analysis, final WikiTagType tagType) {
    return Stream.concat(
        analysis.getCompleteTags(tagType).stream()
            .map(tag -> new GroupedReference(findGroup(tag.startTag()), tag, tag.startTag())),
        analysis.getTags().stream()
            .filter(tag -> tag.kind() == TagKind.SELF_CLOSING)
            .filter(tag -> tag.is(tagType))
            .map(tag -> new GroupedReference(findGroup(tag), tag, tag)));
  }

  public static String findGroup(final TagElement tag) {
    return tag.findAttributeValue(GROUP).map(String::trim).orElse(DEFAULT_GROUP);
  }
}
