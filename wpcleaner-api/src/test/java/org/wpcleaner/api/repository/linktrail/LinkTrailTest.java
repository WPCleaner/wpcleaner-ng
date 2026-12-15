package org.wpcleaner.api.repository.linktrail;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LinkTrailTest {

  private static final String ENGLISH_LINK_TRAIL = "/^([a-z]+)(.*)$/sD";
  private static final String FRENCH_LINK_TRAIL =
      "/^([a-zàâçéèêîôûäëïöüùÇÉÂÊÎÔÛÄËÏÖÜÀÈÙ]+)(.*)$/sDu";
  private static final String TEXT = "[[A|b]]cdé fg";
  private static final int LINK_END = TEXT.indexOf(']') + 2;

  @DisplayName("should end the link trail where the wiki's link trail ends")
  @Test
  void endWithWikiLinkTrail() {
    // GIVEN
    final LinkTrail english = LinkTrail.fromPhpRegex(ENGLISH_LINK_TRAIL).orElseThrow();
    final LinkTrail french = LinkTrail.fromPhpRegex(FRENCH_LINK_TRAIL).orElseThrow();

    // WHEN
    final int englishEnd = english.end(TEXT, LINK_END);
    final int frenchEnd = french.end(TEXT, LINK_END);

    // THEN
    Assertions.assertThat(englishEnd).isEqualTo(TEXT.indexOf('é'));
    Assertions.assertThat(frenchEnd).isEqualTo(TEXT.indexOf(' '));
  }

  @DisplayName("should end the link trail after letters by default and at once without link trail")
  @Test
  void endWithDefaultLinkTrails() {
    // WHEN
    final int lettersEnd = LinkTrail.LETTERS.end(TEXT, LINK_END);
    final int noneEnd = LinkTrail.NONE.end(TEXT, LINK_END);

    // THEN
    Assertions.assertThat(lettersEnd).isEqualTo(TEXT.indexOf(' '));
    Assertions.assertThat(noneEnd).isEqualTo(LINK_END);
  }

  @DisplayName("should follow the modifiers and the empty link trail of the wiki")
  @Test
  void followModifiersAndEmptyLinkTrail() {
    // GIVEN
    final LinkTrail caseInsensitive = LinkTrail.fromPhpRegex("/^([a-z]+)(.*)$/sDi").orElseThrow();
    final LinkTrail empty = LinkTrail.fromPhpRegex("/^()(.*)$/sD").orElseThrow();

    // WHEN
    final int caseInsensitiveEnd = caseInsensitive.end("[[A]]bC d", 5);
    final int emptyEnd = empty.end(TEXT, LINK_END);

    // THEN
    Assertions.assertThat(caseInsensitiveEnd).isEqualTo(7);
    Assertions.assertThat(emptyEnd).isEqualTo(LINK_END);
  }

  @DisplayName("should reject link trails that are not a regular expression with a trail group")
  @Test
  void rejectInvalidLinkTrails() {
    // THEN
    Assertions.assertThat(LinkTrail.fromPhpRegex("^([a-z]+)(.*)$")).isEmpty();
    Assertions.assertThat(LinkTrail.fromPhpRegex("/^([a-z]+(.*)$/sD")).isEmpty();
    Assertions.assertThat(LinkTrail.fromPhpRegex("/^[a-z]+/sD")).isEmpty();
  }
}
