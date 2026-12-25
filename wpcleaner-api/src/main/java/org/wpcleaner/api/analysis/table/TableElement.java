package org.wpcleaner.api.analysis.table;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.tag.TagAttribute;

public record TableElement(
    int begin,
    int end,
    List<TagAttribute> attributes,
    @Nullable TableCaption caption,
    List<TableRow> rows)
    implements Element {

  public TableElement {
    attributes = List.copyOf(attributes);
    rows = List.copyOf(rows);
  }

  public List<TableCell> cells() {
    return rows.stream().flatMap(row -> row.cells().stream()).toList();
  }
}
