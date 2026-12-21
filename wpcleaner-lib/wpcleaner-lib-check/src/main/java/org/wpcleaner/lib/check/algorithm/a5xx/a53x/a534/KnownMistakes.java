package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;

final class KnownMistakes {

  private static final List<String> NON_EXISTING_OPTIONS =
      List.of(
          "align",
          "alt",
          "caption",
          "default",
          "file",
          "horizontal",
          "landscape",
          "largeurpx",
          "links",
          "logo",
          "maxi",
          "nothumb",
          "panorama",
          "portrait",
          "small",
          "text",
          "title",
          "vertical",
          "view",
          "wide",
          "widthpx");

  static final List<OptionSuggestion> ALL =
      Stream.of(
              NON_EXISTING_OPTIONS.stream().map(text -> OptionSuggestion.removal(text, true)),
              replacements("img_border", "border", false, "bordo", "rand"),
              replacements("img_center", "center", true, "align=center", "align:center", "centro"),
              replacements("img_frameless", "frameless", true, "rahmenlos", "безрамки"),
              replacements(
                  "img_left",
                  "left",
                  true,
                  "align=left",
                  "align:left",
                  "esquerda",
                  "esquerra",
                  "gauche",
                  "izquierda",
                  "leftt",
                  "sinistra",
                  "ліворуч",
                  "שמאל"),
              replacements(
                  "img_right",
                  "right",
                  true,
                  "align=right",
                  "align:right",
                  "derecha",
                  "desno",
                  "destra",
                  "direita",
                  "dreta",
                  "droit",
                  "float right",
                  "float=right",
                  "float:right",
                  "floatright",
                  "ight",
                  "rechts",
                  "reght",
                  "rght",
                  "ribght",
                  "richt",
                  "righ",
                  "righjt",
                  "righr",
                  "righte",
                  "rightg",
                  "rightl",
                  "rightt",
                  "rightx",
                  "righty",
                  "right1",
                  "right2",
                  "righy",
                  "righyt",
                  "rigjt",
                  "rignt",
                  "rigt",
                  "rigth",
                  "rigtht",
                  "rihgt",
                  "roght",
                  "rught",
                  "праворуч",
                  "дясно",
                  "справа"),
              replacements(
                  "img_thumbnail",
                  "thumb",
                  true,
                  "mini",
                  "miniatur",
                  "miniatura",
                  "miniaturadaimagem",
                  "miniaturadeimagen",
                  "miniature",
                  "miniatuur",
                  "miniatyr",
                  "thum",
                  "thump",
                  "tuhmb",
                  "tumb",
                  "мини",
                  "ממוזער"),
              replacements(
                  "img_upright",
                  "upright",
                  true,
                  "align=upright",
                  "hochkant",
                  "uoright",
                  "upleft",
                  "uprighht",
                  "uprigt",
                  "uprigth",
                  "uptight"))
          .flatMap(suggestions -> suggestions)
          .toList();

  private KnownMistakes() {}

  private static Stream<OptionSuggestion> replacements(
      final String magicWord,
      final String targetText,
      final boolean automatic,
      final String... mistakes) {
    return Stream.of(mistakes)
        .map(text -> new OptionSuggestion(text, magicWord, targetText, automatic));
  }
}
