package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a081;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.tag.TagElement;

record Reference(
    Element element,
    TagElement startTag,
    String group,
    @Nullable String name,
    String content,
    ReferenceLocation location)
    implements Element {

  private static final String TAG_START = "<ref";
  private static final String OPEN_TAG_END = ">";
  private static final String CLOSED_TAG_END = " />";

  @Override
  public int begin() {
    return element.begin();
  }

  @Override
  public int end() {
    return element.end();
  }

  boolean hasContent() {
    return !content.isEmpty();
  }

  static String openTag(final String group, final String name) {
    return tagStart(group, name) + OPEN_TAG_END;
  }

  static String closedTag(final String group, final String name) {
    return tagStart(group, name) + CLOSED_TAG_END;
  }

  private static String tagStart(final String group, final String name) {
    final String groupAttribute = group.isEmpty() ? "" : " group=\"%s\"".formatted(group);
    return TAG_START + groupAttribute + " name=\"%s\"".formatted(name);
  }
}
