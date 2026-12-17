package org.wpcleaner.lib.check.configuration;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;

public record TemplateParameterValues(String template, String parameter, List<String> values) {

  public TemplateParameterValues {
    values = List.copyOf(values);
  }
}
