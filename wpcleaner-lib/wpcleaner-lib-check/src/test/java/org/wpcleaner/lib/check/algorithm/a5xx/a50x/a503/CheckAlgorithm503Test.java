package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a503;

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
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm503Test {

  private static final int ALGORITHM = 503;

  @Autowired private CheckAlgorithm503 algorithm;

  @DisplayName("should report internal links in titles and suggest their displayed text")
  @Test
  void reportLinksInTitles() {
    // GIVEN
    final String text = "a\n== [[b]] ==\nc\n=== d [[e|f]] g [[h#i]] ===\n";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "[[b]]", "b"), error(text, "[[e|f]]", "f"), error(text, "[[h#i]]", "h#i"));
  }

  @DisplayName("should not report links outside titles")
  @Test
  void ignoreLinksOutsideTitles() {
    // GIVEN
    final String text = "a [[b]]\n== c ==\nd [[e]] == f ==\n* [[g]]\n";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report links in titles written in comments or nowiki")
  @Test
  void ignoreTitlesInIgnoredAreas() {
    // GIVEN
    final String text = "<!--\n== [[a]] ==\n-->\n<nowiki>\n== [[b]] ==\n</nowiki>\n";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private static CheckError error(final String text, final String link, final String replacement) {
    final int begin = text.indexOf(link);
    return new CheckError(
        ALGORITHM, begin, begin + link.length(), List.of(new Replacement(replacement, false)));
  }
}
