package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.template.TemplateElement;

public interface IdentifierElement extends Element {

  String value();

  @Nullable TemplateElement template();

  default boolean isTemplateParameter() {
    return template() != null;
  }
}
