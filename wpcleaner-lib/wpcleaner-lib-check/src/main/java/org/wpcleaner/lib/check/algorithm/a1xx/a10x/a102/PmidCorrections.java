package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a102;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.ArrayList;
import java.util.List;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplate;

record PmidCorrections(List<SuggestedIdentifierTemplate> templates) {

  PmidCorrections {
    templates = List.copyOf(templates);
  }

  List<String> of(final PmidElement pmid) {
    if (pmid.isTemplateParameter() || !PmidElement.isNumber(pmid.value())) {
      return List.of();
    }
    final List<String> corrections = new ArrayList<>();
    corrections.add(PmidElement.PREFIX + " " + pmid.value());
    templates.forEach(template -> corrections.add(template.build(pmid.value())));
    return List.copyOf(corrections);
  }
}
