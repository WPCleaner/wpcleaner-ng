package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a065;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm065Test {

  private static final int ALGORITHM = 65;
  private static final String TITLE = "Lyon";
  private static final String BREAK = "<br>";

  @Autowired private CheckAlgorithm065 algorithm;

  @DisplayName("should report a caption ending with a break")
  @Test
  void reportTrailingBreak() {
    // GIVEN
    final String text = "a [[Fichier:Lyon.jpg|thumb|Vue de Lyon<br />]] b";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text.indexOf("<br"), text.indexOf("]]")));
  }

  @DisplayName("should report all trailing breaks and whitespace between them, not after them")
  @Test
  void reportSeveralTrailingBreaks() {
    // GIVEN
    final String text = "[[Image:Lyon.jpg|Vue de Lyon <br> \n<br/>\n<BR>  ]]";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text.indexOf(BREAK), text.indexOf("<BR>") + BREAK.length()));
  }

  @DisplayName("should report a caption followed by image options")
  @Test
  void reportCaptionBeforeOptions() {
    // GIVEN
    final String text = "[[File:Lyon.jpg|Vue de Lyon<br>|thumb]]";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text.indexOf(BREAK), text.indexOf(BREAK) + BREAK.length()));
  }

  @DisplayName("should report a caption made only of a break")
  @Test
  void reportCaptionOnlyBreak() {
    // GIVEN
    final String text = "[[File:Lyon.jpg|thumb|<br>]]";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text.indexOf(BREAK), text.indexOf(BREAK) + BREAK.length()));
  }

  @DisplayName("should report each image with a trailing break")
  @Test
  void reportEachImage() {
    // GIVEN
    final String text = "[[File:A.jpg|a<br>]] [[File:B.jpg|b]] [[File:C.jpg|c<br>]]";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    final int firstBreak = text.indexOf(BREAK);
    final int lastBreak = text.lastIndexOf(BREAK);
    Assertions.assertThat(errors)
        .containsExactly(
            error(firstBreak, firstBreak + BREAK.length()),
            error(lastBreak, lastBreak + BREAK.length()));
  }

  @DisplayName("should not report a caption ending with another tag")
  @Test
  void ignoreOtherTags() {
    // GIVEN
    final String text = "[[File:Lyon.jpg|thumb|Vue de <span>Lyon</span>]]";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report breaks inside the caption")
  @Test
  void ignoreInnerBreak() {
    // GIVEN
    final String text = "[[File:Lyon.jpg|thumb|Vue<br>de Lyon]] [[File:Lyon.jpg|a<br>'']]";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a break in a parameter other than the caption")
  @Test
  void ignoreOtherParameters() {
    // GIVEN
    final String text = "[[File:Lyon.jpg|Vue<br>|de Lyon]] [[File:Lyon.jpg|alt=a<br>]]";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a break outside images")
  @Test
  void ignoreOutsideImages() {
    // GIVEN
    final String text = "[[Lyon|ville<br>]]<br> [[File:Lyon.jpg]]<br>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report breaks inside comments or nowiki")
  @Test
  void ignoreCommentsAndNowiki() {
    // GIVEN
    final String text =
        "[[File:A.jpg|a<!--<br>-->]] [[File:B.jpg|b<nowiki><br></nowiki>]]"
            + " <!-- [[File:C.jpg|c<br>]] -->";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(title, text);
    return algorithm.analyze(analysis);
  }

  private static CheckError error(final int begin, final int end) {
    return new CheckError(ALGORITHM, begin, end, List.of(new Replacement("", false)));
  }
}
