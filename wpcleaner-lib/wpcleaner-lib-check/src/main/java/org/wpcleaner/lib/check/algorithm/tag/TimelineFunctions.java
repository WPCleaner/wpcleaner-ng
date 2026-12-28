package org.wpcleaner.lib.check.algorithm.tag;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Locale;
import org.wpcleaner.api.analysis.function.FunctionElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateParameter;

public final class TimelineFunctions {

  private static final String FUNCTION_TAG = "tag";

  private TimelineFunctions() {}

  public static boolean isTimelineFunction(final FunctionElement function) {
    return FUNCTION_TAG.equals(function.magicWord())
        && function.parameters().stream()
            .findFirst()
            .map(TemplateParameter::value)
            .filter(
                tagName ->
                    WikiTagType.TIMELINE
                        .getNormalizedName()
                        .equals(tagName.trim().toLowerCase(Locale.ROOT)))
            .isPresent();
  }
}
