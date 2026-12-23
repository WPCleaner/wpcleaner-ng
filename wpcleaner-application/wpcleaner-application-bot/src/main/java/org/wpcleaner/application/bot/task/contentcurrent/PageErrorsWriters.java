package org.wpcleaner.application.bot.task.contentcurrent;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.lib.check.CheckErrorStatus;

public record PageErrorsWriters(
    PageErrorsWriter errors, PageErrorsWriter falsePositives, PageErrorsWriter warnings) {

  public PageErrorsWriter forStatus(final CheckErrorStatus status) {
    return switch (status) {
      case ERROR -> errors;
      case FALSE_POSITIVE -> falsePositives;
      case WARNING -> warnings;
    };
  }
}
