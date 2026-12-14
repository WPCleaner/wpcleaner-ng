package org.wpcleaner.application.gui.javafx.core.pageanalysis.coloration;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.application.gui.core.style.PageAnalysisStylePropertiesInitializer;

@Component
public class ReferenceSyntaxRule implements PageSyntaxRule {

  private static final List<WikiTagType> REFERENCE_TAGS =
      List.of(WikiTagType.REF, WikiTagType.REFERENCES);

  @Override
  public String getStyleName() {
    return PageAnalysisStylePropertiesInitializer.REFERENCE;
  }

  @Override
  public List<RuleRange> getRanges(final PageAnalysis pageAnalysis) {
    return REFERENCE_TAGS.stream()
        .flatMap(type -> pageAnalysis.getClosedTags(type).stream())
        .map(tag -> new RuleRange(tag.begin(), tag.end()))
        .toList();
  }
}
