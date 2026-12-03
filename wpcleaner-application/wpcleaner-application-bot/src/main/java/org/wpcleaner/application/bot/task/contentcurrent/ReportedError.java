package org.wpcleaner.application.bot.task.contentcurrent;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record ReportedError(
    @JsonProperty("algorithm") int algorithm,
    @JsonProperty("text") String text,
    @JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("relatedAreas")
        List<ReportedRelatedArea> relatedAreas,
    @JsonInclude(JsonInclude.Include.NON_DEFAULT) @JsonProperty("falsePositive")
        boolean falsePositive) {

  public ReportedError {
    relatedAreas = relatedAreas == null ? List.of() : List.copyOf(relatedAreas);
  }
}
