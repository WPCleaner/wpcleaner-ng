package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;

record ContentSafety(boolean safe, boolean safeEmpty) {

  private static final String TEMPLATE_START = "{{";
  private static final String TABLE_START = "{|";

  static ContentSafety of(
      final PageAnalysis analysis, final ImageElement image, final ImageParameter lastDescription) {
    final String imageText = analysis.getText().substring(image.begin(), image.end());
    final boolean hasTable = imageText.contains(TABLE_START);
    final boolean hasUnsafeTag =
        analysis.getTags().stream().anyMatch(tag -> isUnsafeTagIn(tag, image));
    final boolean hasUnsafeTagBeforeLastDescription =
        analysis.getTags().stream()
            .filter(tag -> isUnsafeTagIn(tag, image))
            .anyMatch(tag -> tag.begin() <= lastDescription.begin());
    final boolean safe = !hasTable && !hasUnsafeTag && !imageText.contains(TEMPLATE_START);
    return new ContentSafety(safe, !hasTable && !hasUnsafeTagBeforeLastDescription);
  }

  private static boolean isUnsafeTagIn(final TagElement tag, final ImageElement image) {
    return image.begin() <= tag.begin() && tag.begin() < image.end() && isUnsafeTag(tag);
  }

  private static boolean isUnsafeTag(final TagElement tag) {
    return tag.is(WikiTagType.REF) || tag.type().filter(type -> !type.hasWikiContent()).isPresent();
  }
}
