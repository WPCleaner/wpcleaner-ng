package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a550;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.lib.check.Replacement;

final class BlankLinkReplacements {

  private static final String SPACE = " ";
  private static final String NOTHING = "";
  private static final List<String> TYPOGRAPHIC_SPACE_TEXTS =
      List.of(SPACE, "&nbsp;", "''&nbsp;''");
  private static final String PUNCTUATION_BEFORE_SPACE = "«—";
  private static final String PUNCTUATION_AFTER_SPACE = "»:;%—";
  private static final String SPACE_CHARACTERS = " \u00A0";

  private BlankLinkReplacements() {}

  static List<Replacement> of(
      final PageAnalysis analysis, final InternalLinkElement link, final LinkArea area) {
    final String text = analysis.getText();
    final String linkText = link.displayedText();
    final List<Replacement> replacements = new ArrayList<>();
    final boolean typographicSpace =
        TYPOGRAPHIC_SPACE_TEXTS.contains(linkText)
            && (isAt(text, area.begin() - 1, PUNCTUATION_BEFORE_SPACE)
                || isAt(text, area.end(), PUNCTUATION_AFTER_SPACE));
    if (typographicSpace) {
      replacements.add(new Replacement(SPACE, analysis.getPageTitle().isInMainNamespace()));
    }
    replacements.add(new Replacement(NOTHING, false));
    if (!typographicSpace
        && BlankText.hasSpace(linkText)
        && !isAt(text, area.begin() - 1, SPACE_CHARACTERS)
        && !isAt(text, area.end(), SPACE_CHARACTERS)) {
      replacements.add(new Replacement(SPACE, false));
    }
    return replacements;
  }

  private static boolean isAt(final String text, final int index, final String characters) {
    return index >= 0 && index < text.length() && characters.indexOf(text.charAt(index)) >= 0;
  }
}
