package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;

final class ImageOptionKinds {

  static final String ALT = "img_alt";
  static final String UPRIGHT = "img_upright";
  static final String WIDTH = "img_width";
  static final Set<String> FRAME_FORMATS = Set.of("img_frameless", "img_framed", "img_thumbnail");
  static final Set<String> HORIZONTAL_ALIGNMENTS =
      Set.of("img_center", "img_left", "img_none", "img_right");
  static final Set<String> VERTICAL_ALIGNMENTS =
      Set.of(
          "img_baseline",
          "img_bottom",
          "img_middle",
          "img_sub",
          "img_super",
          "img_text_bottom",
          "img_text_top",
          "img_top");
  static final List<String> SUGGESTED =
      List.of(
          ALT,
          "img_baseline",
          "img_border",
          "img_bottom",
          "img_center",
          "img_class",
          "img_framed",
          "img_frameless",
          "img_lang",
          "img_left",
          "img_link",
          "img_lossy",
          "img_manualthumb",
          "img_middle",
          "img_none",
          "img_page",
          "img_right",
          "img_sub",
          "img_super",
          "img_text_bottom",
          "img_text_top",
          "img_thumbnail",
          "img_top",
          UPRIGHT,
          WIDTH);

  private ImageOptionKinds() {}

  static boolean isExclusive(final @Nullable String magicWord) {
    return sameExclusiveGroup(magicWord, magicWord);
  }

  static boolean sameExclusiveGroup(final @Nullable String first, final @Nullable String second) {
    if (first == null || second == null) {
      return false;
    }
    return List.of(FRAME_FORMATS, HORIZONTAL_ALIGNMENTS, VERTICAL_ALIGNMENTS).stream()
        .anyMatch(group -> group.contains(first) && group.contains(second));
  }
}
