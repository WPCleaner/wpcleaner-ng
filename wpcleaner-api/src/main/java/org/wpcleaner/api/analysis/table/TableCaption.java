package org.wpcleaner.api.analysis.table;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.tag.TagAttribute;

public record TableCaption(
    int begin, int end, int contentBegin, List<TagAttribute> attributes, String content) {

  public TableCaption {
    attributes = List.copyOf(attributes);
  }
}
