package org.wpcleaner.api.api.query.prop.templates;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

public enum TemplatesParameters {
  DIRECTION("gtldir"),
  LIMIT("gtllimit"),
  NAMESPACE("gtlnamespace"),
  TEMPLATES("gtltemplates"),
  ;

  public final String value;

  TemplatesParameters(final String value) {
    this.value = value;
  }

  public enum Direction {
    ASCENDING("ascending"),
    DESCENDING("descending"),
    ;

    public final String value;

    Direction(final String value) {
      this.value = value;
    }
  }
}
