package org.wpcleaner.api.analysis.table;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.tag.TagAttribute;

public record TableCell(
    int begin,
    int end,
    int contentBegin,
    boolean header,
    List<TagAttribute> attributes,
    String content)
    implements Element {

  public TableCell {
    attributes = List.copyOf(attributes);
  }
}
