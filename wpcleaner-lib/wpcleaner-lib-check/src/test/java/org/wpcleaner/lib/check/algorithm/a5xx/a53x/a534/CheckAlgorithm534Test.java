package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm534Test {

  private static final int ALGORITHM = 534;
  private static final String DESCRIPTION_KEPT = "Description kept";

  @Autowired private CheckAlgorithm534 algorithm;

  @DisplayName("should suggest an alternative text for an earlier description, not automatically")
  @Test
  void reportSeveralDescriptions() {
    final List<CheckError> errors = analyze("[[File:A.png|thumb|desc one|desc two]]");

    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                18,
                27,
                CheckErrorStatus.ERROR,
                List.of(new Replacement("|alt=desc one", false)),
                List.of(new RelatedArea(28, 36, DESCRIPTION_KEPT))));
  }

  @DisplayName("should remove automatically a description repeated later")
  @Test
  void removeRepeatedDescription() {
    final List<CheckError> errors = analyze("[[File:A.png|thumb|desc one|desc one]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, CheckError::replacements)
        .containsExactly(Assertions.tuple(18, 27, List.of(new Replacement("", true))));
  }

  @DisplayName("should remove automatically a description equal to the image name")
  @Test
  void removeImageNameDescription() {
    final List<CheckError> errors = analyze("[[File:A.png|thumb|A.png|desc]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, CheckError::replacements)
        .containsExactly(Assertions.tuple(18, 24, List.of(new Replacement("", true))));
  }

  @DisplayName("should not remove automatically an image name description next to a template")
  @Test
  void keepImageNameRemovalManualWithTemplate() {
    final List<CheckError> errors = analyze("[[File:A.png|thumb|A.png|desc{{a}}]]");

    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .containsExactly(new Replacement("", false));
  }

  @DisplayName("should not remove automatically an image name description next to a pre tag")
  @Test
  void keepImageNameRemovalManualWithPreTag() {
    final List<CheckError> errors = analyze("[[File:A.png|thumb|A.png|desc<pre>a</pre>]]");

    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .containsExactly(new Replacement("", false));
  }

  @DisplayName("should remove an empty description")
  @Test
  void removeEmptyDescription() {
    final List<CheckError> errors = analyze("[[File:A.png|thumb||desc]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, CheckError::replacements)
        .containsExactly(Assertions.tuple(18, 19, List.of(new Replacement("", true))));
  }

  @DisplayName("should only suggest removing an empty last description")
  @Test
  void removeEmptyLastDescription() {
    final List<CheckError> errors = analyze("[[File:A.png|thumb|desc|]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, CheckError::replacements)
        .containsExactly(Assertions.tuple(23, 24, List.of(new Replacement("", false))));
  }

  @DisplayName("should not suggest automatic replacement of a description containing a template")
  @Test
  void keepUnsafeDescriptionManual() {
    final List<CheckError> errors = analyze("[[File:A.png|thumb|desc one|desc two{{a}}]]");

    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .containsExactly(new Replacement("|alt=desc one", false));
  }

  @DisplayName("should suggest removing an option mistake when the image has a description")
  @Test
  void reportOptionMistakeBeforeDescription() {
    final List<CheckError> errors = analyze("[[File:A.png|thumb|nothing|desc]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end)
        .containsExactly(Assertions.tuple(18, 26));
  }

  @DisplayName("should keep the first frame format and remove the others")
  @Test
  void reportSeveralFormats() {
    final List<CheckError> errors = analyze("[[File:A.png|thumb|thumbnail|desc]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, CheckError::replacements)
        .containsExactly(Assertions.tuple(18, 28, List.of(new Replacement("", true))));
  }

  @DisplayName("should keep border independent of the frame format")
  @Test
  void ignoreBorderWithFormat() {
    Assertions.assertThat(analyze("[[File:A.png|thumb|border|desc]]")).isEmpty();
  }

  @DisplayName("should keep the first horizontal alignment")
  @Test
  void reportSeveralHorizontalAlignments() {
    final List<CheckError> errors = analyze("[[File:A.png|left|right]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, CheckError::replacements)
        .containsExactly(Assertions.tuple(17, 23, List.of(new Replacement("", true))));
  }

  @DisplayName("should not report a format and an alignment together")
  @Test
  void ignoreFormatWithAlignment() {
    Assertions.assertThat(analyze("[[File:A.png|thumb|left|desc]]")).isEmpty();
  }

  @DisplayName("should keep the last alt and keep the removed value in a comment")
  @Test
  void reportSeveralAlt() {
    final List<CheckError> errors = analyze("[[File:A.png|alt=a|alt=b|desc]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, CheckError::replacements)
        .containsExactly(
            Assertions.tuple(12, 18, List.of(new Replacement("", true))),
            Assertions.tuple(18, 24, List.of(new Replacement("|alt=b<!-- alt=a -->", true))));
  }

  @DisplayName("should remove the last duplicate of another option")
  @Test
  void reportSeveralLinks() {
    final List<CheckError> errors = analyze("[[File:A.png|link=a|link=b|desc]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, CheckError::replacements)
        .containsExactly(Assertions.tuple(19, 26, List.of(new Replacement("", true))));
  }

  @DisplayName("should require three sizes without description, as one may be the description")
  @Test
  void ignoreTwoSizesWithoutDescription() {
    Assertions.assertThat(analyze("[[File:A.png|100px|200px]]")).isEmpty();
  }

  @DisplayName("should correct an upright value written with a comma")
  @Test
  void correctUprightValue() {
    final List<CheckError> errors = analyze("[[File:A.png|upright=1,5|desc]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end, CheckError::replacements)
        .containsExactly(
            Assertions.tuple(
                12,
                24,
                List.of(new Replacement("|upright=1.5", true), new Replacement("", false))));
  }

  @DisplayName("should not report correct upright values")
  @Test
  void ignoreCorrectUpright() {
    Assertions.assertThat(analyze("[[File:A.png|upright=0|desc]]")).isEmpty();
  }

  @DisplayName("should not report upright values with a trailing dot or a plus sign")
  @Test
  void ignoreUprightWithTrailingDotOrPlusSign() {
    Assertions.assertThat(
            analyze("[[File:A.png|upright=2.|desc]] [[File:B.png|upright=+1.5|desc]]"))
        .isEmpty();
  }

  @DisplayName("should not report a correct upright value followed by a comment")
  @Test
  void ignoreUprightWithComment() {
    Assertions.assertThat(analyze("[[File:A.png|upright=1.7<!-- max -->|desc]]")).isEmpty();
  }

  @DisplayName("should not correct automatically an upright value containing a comment")
  @Test
  void keepUprightCorrectionManualWithComment() {
    final List<CheckError> errors = analyze("[[File:A.png|upright=1,5<!-- max -->|desc]]");

    Assertions.assertThat(errors)
        .extracting(CheckError::replacements)
        .containsExactly(
            List.of(new Replacement("|upright=1.5", false), new Replacement("", false)));
  }

  @DisplayName("should not report video options as descriptions")
  @Test
  void ignoreVideoOptions() {
    Assertions.assertThat(analyze("[[File:A.webm|thumb|thumbtime=2|start=3|desc]]")).isEmpty();
  }

  @DisplayName("should not report the cells of a table inside the description")
  @Test
  void ignoreTableInDescription() {
    Assertions.assertThat(analyze("[[File:A.png|thumb|desc\n{|\n|-\n| a || b\n|}\n]]")).isEmpty();
  }

  @DisplayName("should not report an option containing a comment")
  @Test
  void ignoreOptionWithComment() {
    Assertions.assertThat(analyze("[[File:A.png|thumb <!-- | left -->|600px<!--max-->|desc]]"))
        .isEmpty();
  }

  @DisplayName("should not report an image with a single description and single options")
  @Test
  void ignoreCorrectImage() {
    Assertions.assertThat(analyze("[[File:A.png|thumb|alt=a|desc]] [[File:B.png]]")).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Title", text));
  }
}
