package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a506;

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
import org.wpcleaner.lib.check.CheckSpringBootTest;

@CheckSpringBootTest
class CheckAlgorithm506Test {

  private static final int ALGORITHM = 506;

  @Autowired private CheckAlgorithm506 algorithm;

  @DisplayName("should report references with a numeric name, whole tag, in text order")
  @Test
  void reportNumericNames() {
    // GIVEN
    final String text =
        """
        A<ref name="1">Source</ref>
        B<ref name=2 />
        C<ref name = " 34 "/>
        D<ref group="g" name='5'>Source</ref>
        E<ref NAME="6">Source</ref>""";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<ref name=\"1\">Source</ref>"),
            error(text, "<ref name=2 />"),
            error(text, "<ref name = \" 34 \"/>"),
            error(text, "<ref group=\"g\" name='5'>Source</ref>"),
            error(text, "<ref NAME=\"6\">Source</ref>"));
  }

  @DisplayName("should not report other names")
  @Test
  void ignoreOtherNames() {
    // GIVEN
    final String text =
        """
        <ref name="a1">S</ref>
        <ref name="1a"/>
        <ref name="1.5"/>
        <ref name="">S</ref>
        <ref name=" "/>
        <ref>S</ref>
        <ref group="1">S</ref>
        <references name="1"/>
        <span name="1"/>
        <ref name="x:1">S</ref>""";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private static CheckError error(final String text, final String tag) {
    final int begin = text.indexOf(tag);
    return new CheckError(ALGORITHM, begin, begin + tag.length(), List.of());
  }
}
