package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a062;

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
class CheckAlgorithm062Test {

  private static final int ALGORITHM = 62;
  private static final String PREFIX = "www.";

  @Autowired private CheckAlgorithm062 algorithm;

  @DisplayName("should report URLs without protocol in references")
  @Test
  void reportUrlWithoutProtocol() {
    // GIVEN
    final String text =
        """
        A<ref>www.example.org</ref>
        B<ref name="b">See www.example.org/page.</ref>
        C<ref>[www.example.org Example]</ref>
        D<ref>{{Cite web|title=T www.example.org}}</ref>
        E<ref>www.1.org and www.2.org</ref>
        F<ref>web.archive.org/web/2020/www.example.org</ref>
        G<ref>end www.a</ref>""";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<ref>" + PREFIX),
            error(text, "See " + PREFIX),
            error(text, "[" + PREFIX),
            error(text, "T " + PREFIX),
            error(text, PREFIX + "1"),
            error(text, PREFIX + "2"),
            error(text, "2020/" + PREFIX),
            error(text, "end " + PREFIX));
  }

  @DisplayName("should not report URLs outside references or already valid")
  @Test
  void ignoreValidUrls() {
    // GIVEN
    final String text =
        """
        www.example.org outside
        <ref name="www.example.org" />
        <ref>http://www.example.org</ref>
        <ref>[http://www.example.org Example]</ref>
        <ref>[//www.example.org Example]</ref>
        <ref>{{Lien web|url=http://www.example.org}}</ref>
        <ref>{{Lien web|url=www.example.org}}</ref>
        <ref>{{Lien web|url= www.example.org}}</ref>
        <ref>{{Lien web|www.example.org}}</ref>
        <ref><!-- www.example.org --></ref>
        <ref><nowiki>www.example.org</nowiki></ref>
        <ref>www.</ref>
        <ref>www..org</ref>""";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report free URLs with a path containing www")
  @Test
  void ignoreFreeUrlPath() {
    // GIVEN
    final String text = "<ref>see https://archive.org/https://www.example.org</ref>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private static CheckError error(final String text, final String context) {
    final int begin = text.indexOf(PREFIX, text.indexOf(context));
    return new CheckError(
        ALGORITHM,
        begin,
        begin + PREFIX.length(),
        List.of(new Replacement("http://" + PREFIX, false), new Replacement("", false)));
  }
}
