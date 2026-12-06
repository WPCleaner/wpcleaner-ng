package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;

public final class IdentifierValues {

  private IdentifierValues() {}

  public static Optional<TemplateParameter> findParameter(
      final TemplateElement template, final int index) {
    return template.parameters().stream()
        .filter(parameter -> parameter.begin() <= index && index < parameter.end())
        .findFirst();
  }
}
