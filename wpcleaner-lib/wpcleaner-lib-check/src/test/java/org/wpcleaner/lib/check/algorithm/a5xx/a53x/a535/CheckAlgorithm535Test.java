package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a535;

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
class CheckAlgorithm535Test {

  private static final int ALGORITHM = 535;

  @Autowired private CheckAlgorithm535 algorithm;

  @DisplayName("should move the font tags inside an internal link, automatically")
  @Test
  void internalLink() {
    // WHEN
    final List<CheckError> errors = analyze("A <font color=red>[[Test]]</font> b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                33,
                List.of(new Replacement("[[Test|<font color=red>Test</font>]]", true))));
  }

  @DisplayName("should keep the anchor, the colon and the text of an internal link")
  @Test
  void internalLinkWithAnchorColonAndText() {
    // WHEN
    final List<CheckError> errors = analyze("<font color=red>[[:Category:Test#Part|shown]]</font>");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                52,
                List.of(
                    new Replacement(
                        "[[:Category:Test#Part|<font color=red>shown</font>]]", true))));
  }

  @DisplayName("should use the target with its anchor as text when the internal link has none")
  @Test
  void internalLinkWithAnchorOnly() {
    // WHEN
    final List<CheckError> errors = analyze("<font color=red>[[Test#Part]]</font>");

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst().text())
        .containsExactly("[[Test#Part|<font color=red>Test#Part</font>]]");
  }

  @DisplayName("should keep the spaces and line breaks around the link")
  @Test
  void keepSurroundingWhitespace() {
    // WHEN
    final List<CheckError> errors = analyze("<font color=red> [[Test]]\n</font>");

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst().text())
        .containsExactly(" [[Test|<font color=red>Test</font>]]\n");
  }

  @DisplayName("should move the font tags inside an external link")
  @Test
  void externalLink() {
    // WHEN
    final List<CheckError> errors = analyze("<font color=red>[https://example.org text]</font>");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                49,
                List.of(
                    new Replacement("[https://example.org <font color=red>text</font>]", true))));
  }

  @DisplayName("should report an external link without text with no replacement")
  @Test
  void externalLinkWithoutText() {
    // WHEN
    final List<CheckError> errors = analyze("<font color=red>[https://example.org]</font>");

    // THEN
    Assertions.assertThat(errors).containsExactly(new CheckError(ALGORITHM, 0, 44, List.of()));
  }

  @DisplayName("should not report a bare URL")
  @Test
  void bareUrl() {
    // WHEN
    final List<CheckError> errors = analyze("<font color=red>https://example.org</font>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should keep the colon of an interwiki link")
  @Test
  void interwikiLinkWithColon() {
    // WHEN
    final List<CheckError> errors = analyze("<font color=red>[[:aen:Test|text]]</font>");

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst().text())
        .containsExactly("[[:aen:Test|<font color=red>text</font>]]");
  }

  @DisplayName("should move the font tags inside an interwiki link")
  @Test
  void interwikiLink() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "<font color=red>[[aen:Test#Part|text]]</font> <font color=red>[[aen:Other]]</font>");

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst().text())
        .containsExactly(
            "[[aen:Test#Part|<font color=red>text</font>]]",
            "[[aen:Other|<font color=red>aen:Other</font>]]");
  }

  @DisplayName("should not replace automatically when the font tag has other attributes")
  @Test
  void otherAttributes() {
    // WHEN
    final List<CheckError> errors =
        analyze("<font color=red size=2>[[Test]]</font> <FONT size=2 COLOR=red>[[Other]]</FONT>");

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst().automatic())
        .containsExactly(false, false);
  }

  @DisplayName("should not report a font tag without color")
  @Test
  void withoutColor() {
    // WHEN
    final List<CheckError> errors = analyze("<font>[[Test]]</font> <font size=2>[[Test]]</font>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a font tag containing more than a link")
  @Test
  void moreThanLink() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "<font color=red>a [[Test]]</font> <font color=red>[[A]] [[B]]</font>"
                + " <font color=red>[[Test]] b</font> <font color=red>text</font>"
                + " <font color=red></font>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a link already containing the font tags, or an unclosed font")
  @Test
  void otherCases() {
    // WHEN
    final List<CheckError> errors =
        analyze("[[Test|<font color=red>Test</font>]] <font color=red>[[Test]]");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report font tags in comments or nowiki")
  @Test
  void ignoreNonWikiAreas() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "<!-- <font color=red>[[A]]</font> --><nowiki><font color=red>[[B]]</font></nowiki>"
                + "<font color=red>[[C]]</font>");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(82);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Title", text));
  }
}
