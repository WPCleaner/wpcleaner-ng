package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a555;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm555Test {

  private static final int ALGORITHM = 555;

  @Autowired private CheckAlgorithm555 algorithm;

  @DisplayName("should report a nowiki tag with the surrounding word")
  @Test
  void detectNowiki() {
    // GIVEN
    final String text = "Some wo<nowiki/>rd here";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 5, 18, List.of(new Replacement("word", true))));
  }

  @CsvSource(
      delimiter = '!',
      value = {
        "a <nowiki/> b!''",
        "a <NOWIKI /> b!''",
        "a <nowiki></nowiki> b!''",
        "a <nowiki>b (c), 1.</nowiki> d!b (c), 1.",
        "a;<nowiki/>: b!''",
        "a*<nowiki/>/ b!''",
        "a.<nowiki/>,b!''",
        "[http://a.com b <nowiki/> c]!''",
        "a'<nowiki/> b!''",
        "a <nowiki/>'b!''",
        "a\u00A0<nowiki/>\u00A0b!''",
        "<nowiki>a</nowiki>!a",
        "{{a|b <nowiki/> c}}!''"
      })
  @DisplayName("should automatically replace a nowiki tag with its content")
  @ParameterizedTest
  void removeNowiki(final String text, final String replacement) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(
            error ->
                Assertions.assertThat(error.replacements())
                    .containsExactly(new Replacement(replacement, true)));
  }

  @DisplayName("should not report other nowiki tags")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[a]]<nowiki/> b",
        "a <nowiki/>{{b}}",
        "a|<nowiki/> b",
        "a <nowiki/>= b",
        "a'<nowiki/>'b",
        "a <nowiki>[[b]]</nowiki> c",
        "a <nowiki>b:</nowiki> c",
        "a <nowiki>'</nowiki> c",
        "<!-- a <nowiki/> b -->",
        "<pre>a <nowiki/> b</pre>",
        "a <nowiki> b",
        "a </nowiki> b",
        "{{a|b= <nowiki/> c}}",
        "{{a| <nowiki/> c}}",
        "{{a|b=\n<nowiki/>c}}",
        "{{#if:x| <nowiki/> c}}"
      })
  void ignoreOtherNowiki(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not remove a nowiki tag automatically when the display could change")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "ISBN <nowiki/>123",
        "ISSN<nowiki/> 123",
        "PMID\n<nowiki/>123",
        "a <nowiki>RFC 12</nowiki> b",
        "http:<nowiki/>//a.com",
        "http:/<nowiki/>/a.com",
        "a\n<nowiki/> b",
        "a\n<nowiki/>* b",
        "a\n<nowiki/>: b",
        "a\n<nowiki/>; b",
        "a\n<nowiki/>\nb",
        "<nowiki/> b",
        "a\n<nowiki> b</nowiki>",
        "[http://a.com <nowiki/>b]"
      })
  void manualRemoval(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(
            error ->
                Assertions.assertThat(error.replacements())
                    .isNotEmpty()
                    .extracting(Replacement::automatic)
                    .containsOnly(false));
  }

  @DisplayName("should ignore a blank content at the beginning of a line")
  @Test
  void blankContentAtLineStart() {
    // WHEN
    final List<CheckError> errors = analyze("a\n<nowiki> </nowiki>b");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(
            error ->
                Assertions.assertThat(error.replacements())
                    .containsExactly(new Replacement("b", true)));
  }

  @CsvSource(
      delimiter = '!',
      value = {
        "a<nowiki/>http://b.com!a http!true!ahttp!false",
        "a <nowiki>c</nowiki>http://b.com!c http!true!chttp!false",
        "http://b.com<nowiki/>. a!'com '!false!com!false",
        "http://b.com<nowiki></nowiki>a!'com a'!false!coma!false",
        "[http://b.com <nowiki/>a]!' a'!false!a!false"
      })
  @DisplayName("should suggest a space around external links")
  @ParameterizedTest
  void spaceAroundExternalLink(
      final String text,
      final String spaced,
      final boolean spacedAutomatic,
      final String removed,
      final boolean removedAutomatic) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(
            error ->
                Assertions.assertThat(error.replacements())
                    .containsExactly(
                        new Replacement(spaced, spacedAutomatic),
                        new Replacement(removed, removedAutomatic)));
  }

  @CsvSource(
      delimiter = '!',
      value = {"http://b.com<nowiki/>a!com a", "http://b.com<nowiki/>(a)!'com '"})
  @DisplayName("should keep a bare URL separated from the following text")
  @ParameterizedTest
  void separateBareUrl(final String text, final String replacement) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(
            error ->
                Assertions.assertThat(error.replacements())
                    .containsExactly(new Replacement(replacement, true)));
  }

  @DisplayName("should automatically remove a nowiki tag after a bare URL ending a line")
  @ParameterizedTest
  @ValueSource(strings = {"http://b.com<nowiki/>", "http://b.com<nowiki/>\na"})
  void removeAfterBareUrlEndingLine(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(
            error ->
                Assertions.assertThat(error.replacements())
                    .containsExactly(new Replacement("com ", false), new Replacement("com", true)));
  }

  @DisplayName("should not remove a nowiki tag automatically outside the main namespace")
  @Test
  void manualOutsideMainNamespace() {
    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("User:Test", "a <nowiki/> b"));

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(
            error ->
                Assertions.assertThat(error.replacements())
                    .containsExactly(new Replacement("", false)));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }
}
