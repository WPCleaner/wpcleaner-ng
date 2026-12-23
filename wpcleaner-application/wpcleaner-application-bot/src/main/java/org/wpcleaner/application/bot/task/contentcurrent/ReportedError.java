package org.wpcleaner.application.bot.task.contentcurrent;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.wpcleaner.lib.check.CheckErrorStatus;

public record ReportedError(
    @JsonProperty("algorithm") int algorithm,
    @JsonProperty("text") String text,
    @JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("relatedAreas")
        List<ReportedRelatedArea> relatedAreas,
    @JsonIgnore CheckErrorStatus status) {

  public ReportedError {
    relatedAreas = relatedAreas == null ? List.of() : List.copyOf(relatedAreas);
    status = status == null ? CheckErrorStatus.ERROR : status;
  }
}
