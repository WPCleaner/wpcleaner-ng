package org.wpcleaner.lib.check.algorithm.identifier;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.template.TemplateBuilder;

public record SuggestedIdentifierTemplate(String name, String parameter) {

  public String build(final String value) {
    return TemplateBuilder.from(name).withParameter(parameter, value).build();
  }
}
