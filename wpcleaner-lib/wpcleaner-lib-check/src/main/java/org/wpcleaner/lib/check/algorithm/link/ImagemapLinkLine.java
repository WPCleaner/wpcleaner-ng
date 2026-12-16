package org.wpcleaner.lib.check.algorithm.link;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

public final class ImagemapLinkLine {

  private static final char LINE_END = '\n';

  private ImagemapLinkLine() {}

  public static CheckError createError(
      final int algorithmNumber,
      final String text,
      final CompleteTagElement imagemap,
      final InternalLinkElement link) {
    final int lineBegin = text.lastIndexOf(LINE_END, link.begin() - 1) + 1;
    final int nextLineEnd = text.indexOf(LINE_END, link.end());
    final int lineEnd =
        Math.min(nextLineEnd < 0 ? text.length() : nextLineEnd, imagemap.endTag().begin());
    final boolean deletable =
        lineBegin > imagemap.startTag().end()
            && lineEnd < text.length()
            && text.charAt(lineEnd) == LINE_END;
    return new CheckError(
        algorithmNumber,
        lineBegin,
        lineEnd,
        deletable ? List.of(new Replacement("", false)) : List.of());
  }
}
