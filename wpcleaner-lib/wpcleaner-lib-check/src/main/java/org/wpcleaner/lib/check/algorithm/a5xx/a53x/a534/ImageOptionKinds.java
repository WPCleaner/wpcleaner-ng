package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.image.ImageParameter;

final class ImageOptionKinds {

  static final Set<String> FRAME_FORMATS =
      Set.of(ImageParameter.FRAMELESS, ImageParameter.FRAMED, ImageParameter.THUMBNAIL);
  static final Set<String> HORIZONTAL_ALIGNMENTS =
      Set.of(ImageParameter.CENTER, ImageParameter.LEFT, ImageParameter.NONE, ImageParameter.RIGHT);
  static final Set<String> VERTICAL_ALIGNMENTS =
      Set.of(
          ImageParameter.BASELINE,
          ImageParameter.BOTTOM,
          ImageParameter.MIDDLE,
          ImageParameter.SUB,
          ImageParameter.SUPER,
          ImageParameter.TEXT_BOTTOM,
          ImageParameter.TEXT_TOP,
          ImageParameter.TOP);
  static final List<String> SUGGESTED =
      List.of(
          ImageParameter.ALT,
          ImageParameter.BASELINE,
          ImageParameter.BORDER,
          ImageParameter.BOTTOM,
          ImageParameter.CENTER,
          ImageParameter.CLASS,
          ImageParameter.FRAMED,
          ImageParameter.FRAMELESS,
          ImageParameter.LANG,
          ImageParameter.LEFT,
          ImageParameter.LINK,
          ImageParameter.LOSSY,
          ImageParameter.MANUAL_THUMB,
          ImageParameter.MIDDLE,
          ImageParameter.NONE,
          ImageParameter.PAGE,
          ImageParameter.RIGHT,
          ImageParameter.SUB,
          ImageParameter.SUPER,
          ImageParameter.TEXT_BOTTOM,
          ImageParameter.TEXT_TOP,
          ImageParameter.THUMBNAIL,
          ImageParameter.TOP,
          ImageParameter.UPRIGHT,
          ImageParameter.WIDTH);

  private ImageOptionKinds() {}

  static boolean isExclusive(final @Nullable String magicWord) {
    return sameExclusiveGroup(magicWord, magicWord);
  }

  static boolean sameExclusiveGroup(final @Nullable String first, final @Nullable String second) {
    if (first == null || second == null) {
      return false;
    }
    return Stream.of(FRAME_FORMATS, HORIZONTAL_ALIGNMENTS, VERTICAL_ALIGNMENTS)
        .anyMatch(group -> group.contains(first) && group.contains(second));
  }
}
