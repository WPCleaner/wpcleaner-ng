package org.wpcleaner.api.analysis.tag;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.Element;

public record ClosedTagElement(TagElement startTag, Element element) implements Element {

  public static ClosedTagElement of(final CompleteTagElement tag) {
    return new ClosedTagElement(tag.startTag(), tag);
  }

  public static ClosedTagElement ofSelfClosing(final TagElement tag) {
    return new ClosedTagElement(tag, tag);
  }

  @Override
  public int begin() {
    return element.begin();
  }

  @Override
  public int end() {
    return element.end();
  }

  public boolean is(final TagType type) {
    return startTag.is(type);
  }
}
