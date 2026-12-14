package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a509;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.repository.linktrail.LinkTrail;
import org.wpcleaner.api.repository.linktrail.LinkTrailRepository;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm509Test {

  private static final int ALGORITHM = 509;

  @Autowired private CheckAlgorithm509 algorithm;
  @Autowired private LinkTrailRepository linkTrailRepository;

  @AfterEach
  void resetLinkTrails() {
    linkTrailRepository.logout(
        new ConnectedUser(
            false, PageAnalysisTestFactory.ENGLISH_WIKI, "", false, List.of(), List.of()));
  }

  @DisplayName("should compact a link followed by letters")
  @Test
  void compactLink() {
    // GIVEN
    final String text = "a [[Paris|Pari]]sian b";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "[[Paris|Pari]]sian", "[[Paris]]ian"));
  }

  @DisplayName("should keep the target, the anchor and the text of the link")
  @Test
  void keepTargetAnchorAndText() {
    // GIVEN
    final String text = "a [[Lyon#Histoire|la ville]]s b [[Lyon|ville ]]x c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "[[Lyon#Histoire|la ville]]s", "[[Lyon#Histoire|la villes]]"),
            error(text, "[[Lyon|ville ]]x", "[[Lyon|ville x]]"));
  }

  @DisplayName("should keep the leading colon")
  @Test
  void keepLeadingColon() {
    // GIVEN
    final String text = "a [[:Catégorie:Lyon|villes]]é b";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "[[:Catégorie:Lyon|villes]]é", "[[:Catégorie:Lyon|villesé]]"));
  }

  @DisplayName("should compact a link with the link trail of the wiki")
  @Test
  void compactWithWikiLinkTrail() {
    // GIVEN
    linkTrailRepository.setLinkTrail(
        PageAnalysisTestFactory.ENGLISH_WIKI,
        LinkTrail.fromPhpRegex("/^([a-z]+)(.*)$/sD").orElseThrow());
    final String text = "a [[Paris|Pari]]sé b [[Lyon|ville]]é c";

    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(
            PageAnalysisTestFactory.createPageAnalysis(
                PageAnalysisTestFactory.ENGLISH_WIKI, "Paris", text));

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "[[Paris|Pari]]s", "[[Paris]]"));
  }

  @DisplayName("should not report links without text or without letters after")
  @Test
  void ignoreOtherLinks() {
    // GIVEN
    final String text = "[[Paris]]s [[Paris|Pari]] [[Paris|Pari]]1 [[Paris|Pari]] s [[Paris|]]s";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report links in comments or nowiki")
  @Test
  void ignoreIgnoredAreas() {
    // GIVEN
    final String text = "<!-- [[A|b]]c --> <nowiki>[[A|b]]c</nowiki>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report images")
  @Test
  void ignoreImages() {
    // GIVEN
    final String text = "[[File:A.jpg|thumb]]c";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should compact all the links with the global fix")
  @Test
  void globalFix() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis("Paris", "a [[A|b]]c d [[E|f]]g");

    // WHEN
    final List<GlobalFix> fixes = algorithm.globalFixes();

    // THEN
    Assertions.assertThat(fixes).hasSize(1);
    Assertions.assertThat(fixes.getFirst().fixedText().apply(analysis))
        .isEqualTo("a [[A|bc]] d [[E|fg]]");
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private static CheckError error(final String text, final String found, final String replacement) {
    final int begin = text.indexOf(found);
    return new CheckError(
        ALGORITHM, begin, begin + found.length(), List.of(new Replacement(replacement, true)));
  }
}
