package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a526;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;

record YearLinkSettings(
    int minLength, int maxLength, int minBelow, int minAbove, List<HelpRequest> helpRequests) {

  private static final String PARAMETER_MIN_LENGTH = "min_length";
  private static final String PARAMETER_MAX_LENGTH = "max_length";
  private static final String PARAMETER_MIN_BELOW = "min_below";
  private static final String PARAMETER_MIN_ABOVE = "min_above";
  private static final String PARAMETER_ASK_HELP = "ask_help";
  private static final String FIELD_LABEL = "label";
  private static final String FIELD_TEXT = "text";
  private static final int DEFAULT_MIN_LENGTH = 3;
  private static final int DEFAULT_MAX_LENGTH = 4;
  private static final int DEFAULT_MIN_DIFFERENCE = 1;
  private static final int LONGEST_PARSABLE_YEAR = 18;

  static YearLinkSettings read(final CheckAlgorithmConfiguration configuration) {
    return new YearLinkSettings(
        configuration.getInteger(PARAMETER_MIN_LENGTH, DEFAULT_MIN_LENGTH),
        Math.min(
            configuration.getInteger(PARAMETER_MAX_LENGTH, DEFAULT_MAX_LENGTH),
            LONGEST_PARSABLE_YEAR),
        configuration.getInteger(PARAMETER_MIN_BELOW, DEFAULT_MIN_DIFFERENCE),
        configuration.getInteger(PARAMETER_MIN_ABOVE, DEFAULT_MIN_DIFFERENCE),
        configuration.getFieldValues(PARAMETER_ASK_HELP, List.of(FIELD_LABEL, FIELD_TEXT)).stream()
            .filter(fields -> fields.containsKey(FIELD_LABEL) && fields.containsKey(FIELD_TEXT))
            .map(fields -> new HelpRequest(fields.get(FIELD_LABEL), fields.get(FIELD_TEXT)))
            .toList());
  }
}
