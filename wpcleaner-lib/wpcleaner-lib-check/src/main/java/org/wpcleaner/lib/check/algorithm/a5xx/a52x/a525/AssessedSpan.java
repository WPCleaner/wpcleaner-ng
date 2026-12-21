package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a525;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;

record AssessedSpan(ClosedTagElement span, SpanAssessment assessment) implements Element {

  @Override
  public int begin() {
    return span.begin();
  }

  @Override
  public int end() {
    return span.end();
  }
}
