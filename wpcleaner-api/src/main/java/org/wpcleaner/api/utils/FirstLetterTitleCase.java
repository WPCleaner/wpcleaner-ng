package org.wpcleaner.api.utils;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

final class FirstLetterTitleCase {

  // Same list as $wgOverrideUcfirstCharacters in the Wikimedia configuration
  // (wmf-config/UcfirstOverrides.php), letters that MediaWiki keeps in lower case on Wikimedia
  // wikis
  private static final Set<Integer> WIKIMEDIA_UNCHANGED_FIRST_LETTERS =
      Stream.of(
              IntStream.of(0x00DF, 0x019B, 0x0264, 0x1C8A, 0xA7CD, 0xA7CF, 0xA7D3, 0xA7D5, 0xA7DB),
              IntStream.rangeClosed(0x10D70, 0x10D85),
              IntStream.rangeClosed(0x16EBB, 0x16ED3))
          .flatMapToInt(Function.identity())
          .boxed()
          .collect(Collectors.toUnmodifiableSet());

  private static final Map<Integer, String> SEVERAL_CHARACTERS_TITLE_CASES =
      Map.ofEntries(
          Map.entry(0x0149, "\u02BCN"),
          Map.entry(0x01F0, "J\u030C"),
          Map.entry(0x0390, "\u0399\u0308\u0301"),
          Map.entry(0x03B0, "\u03A5\u0308\u0301"),
          Map.entry(0x0587, "\u0535\u0582"),
          Map.entry(0x1E96, "H\u0331"),
          Map.entry(0x1E97, "T\u0308"),
          Map.entry(0x1E98, "W\u030A"),
          Map.entry(0x1E99, "Y\u030A"),
          Map.entry(0x1E9A, "A\u02BE"),
          Map.entry(0x1F50, "\u03A5\u0313"),
          Map.entry(0x1F52, "\u03A5\u0313\u0300"),
          Map.entry(0x1F54, "\u03A5\u0313\u0301"),
          Map.entry(0x1F56, "\u03A5\u0313\u0342"),
          Map.entry(0x1FB2, "\u1FBA\u0345"),
          Map.entry(0x1FB4, "\u0386\u0345"),
          Map.entry(0x1FB6, "\u0391\u0342"),
          Map.entry(0x1FB7, "\u0391\u0342\u0345"),
          Map.entry(0x1FC2, "\u1FCA\u0345"),
          Map.entry(0x1FC4, "\u0389\u0345"),
          Map.entry(0x1FC6, "\u0397\u0342"),
          Map.entry(0x1FC7, "\u0397\u0342\u0345"),
          Map.entry(0x1FD2, "\u0399\u0308\u0300"),
          Map.entry(0x1FD3, "\u0399\u0308\u0301"),
          Map.entry(0x1FD6, "\u0399\u0342"),
          Map.entry(0x1FD7, "\u0399\u0308\u0342"),
          Map.entry(0x1FE2, "\u03A5\u0308\u0300"),
          Map.entry(0x1FE3, "\u03A5\u0308\u0301"),
          Map.entry(0x1FE4, "\u03A1\u0313"),
          Map.entry(0x1FE6, "\u03A5\u0342"),
          Map.entry(0x1FE7, "\u03A5\u0308\u0342"),
          Map.entry(0x1FF2, "\u1FFA\u0345"),
          Map.entry(0x1FF4, "\u038F\u0345"),
          Map.entry(0x1FF6, "\u03A9\u0342"),
          Map.entry(0x1FF7, "\u03A9\u0342\u0345"),
          Map.entry(0xFB00, "Ff"),
          Map.entry(0xFB01, "Fi"),
          Map.entry(0xFB02, "Fl"),
          Map.entry(0xFB03, "Ffi"),
          Map.entry(0xFB04, "Ffl"),
          Map.entry(0xFB05, "St"),
          Map.entry(0xFB06, "St"),
          Map.entry(0xFB13, "\u0544\u0576"),
          Map.entry(0xFB14, "\u0544\u0565"),
          Map.entry(0xFB15, "\u0544\u056B"),
          Map.entry(0xFB16, "\u054E\u0576"),
          Map.entry(0xFB17, "\u0544\u056D"));

  private FirstLetterTitleCase() {
    // Utility class
  }

  static String of(final int letter) {
    if (WIKIMEDIA_UNCHANGED_FIRST_LETTERS.contains(letter)) {
      return Character.toString(letter);
    }
    final String severalCharactersTitleCase = SEVERAL_CHARACTERS_TITLE_CASES.get(letter);
    if (severalCharactersTitleCase != null) {
      return severalCharactersTitleCase;
    }
    return Character.toString(Character.toTitleCase(letter));
  }
}
