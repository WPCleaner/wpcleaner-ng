package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a549;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;

record MergedText(String text, boolean automatic) {

  private static final String APOSTROPHE = "'";

  static MergedText of(final SplitLink splitLink) {
    final StringBuilder merged = new StringBuilder();
    boolean automatic = true;
    String previousText = "";
    final List<InternalLinkElement> links = splitLink.links();
    for (int index = 0; index < links.size(); index++) {
      final LinkText linkText = LinkText.of(links.get(index).displayedText());
      final boolean repeated = linkText.text().equals(previousText);
      automatic &= !linkText.text().equalsIgnoreCase(previousText);
      previousText = linkText.text();
      if (index > 0) {
        final String separator = splitLink.separators().get(index - 1);
        merged.append(separator);
        automatic &= !separator.startsWith(APOSTROPHE) && !separator.endsWith(APOSTROPHE);
      }
      if (!repeated && !linkText.isOnlyNowiki()) {
        automatic &=
            !(linkText.text().startsWith(APOSTROPHE) && merged.toString().endsWith(APOSTROPHE));
        automatic &= !linkText.nowiki() && !linkText.isOnlyPunctuation();
        merged.append(linkText.text());
      }
    }
    return new MergedText(merged.toString(), automatic && !merged.isEmpty());
  }
}
