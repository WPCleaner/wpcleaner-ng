package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a104;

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
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm104Test {

  private static final int ALGORITHM = 104;
  private static final String TITLE = "Page";

  @Autowired private CheckAlgorithm104 algorithm;

  @DisplayName("should suggest a quoted name for a broken reference name")
  @ParameterizedTest(name = "{0} -> {1} (automatic: {2})")
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "<ref name=\"abc>|<ref name=\"abc\">|true",
        "<ref name=abc\">|<ref name=\"abc\">|true",
        "< ref name=”abc”>|< ref name=\"abc\">|true",
        "<REF NAME=\"abc>|<REF NAME=\"abc\">|true",
        "<ref name=\"a b/>|<ref name=\"a b\" />|false",
        "<ref name='abc\">|<ref name=\"abc\">|false",
        "<ref name=\"ab'>|<ref name=\"ab\">|true",
        "<ref name=a b\">|<ref name=\"a b\">|true",
        "<ref name=\"abc/ >|<ref name=\"abc\" />|true",
        "<ref name=\"abc '>|<ref name=\"abc\">|true",
        "<ref name abc>|<ref name=\"abc\">|false",
        "<ref name=”abc\">|<ref name=\"abc\">|false",
        "<ref name=abc'>|<ref name=\"abc\">|false",
        "<ref name=\"a:b>|<ref name=\"a:b\">|false",
        "<ref name=a:b\">|<ref name=\"a:b\">|false",
        "<ref name=\"a:b\u00a0>|<ref name=\"a:b\">|false",
        "<ref name=a:b c>|<ref name=\"a:b c\">|false",
        "<ref name>|<ref>|true",
        "<ref name >|<ref>|true",
        "<ref name=\"\">|<ref>|true",
        "<ref NAME=\"\">|<ref>|true",
        "<ref name=>|<ref>|true",
        "<ref name= \" >|<ref>|false",
      })
  void suggestQuotedName(final String tag, final String replacement, final boolean automatic) {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(TITLE, "\"" + tag + "text</ref> b");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 1, 1 + tag.length(), List.of(new Replacement(replacement, automatic))));
  }

  @DisplayName("should suggest straight quotes for a name between typographic quotes")
  @ParameterizedTest(name = "{0} -> {1} (automatic: {2})")
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "<ref name=“abbaye”>|<ref name=\"abbaye\">|true",
        "<ref name=”a:b”>|<ref name=\"a:b\">|true",
        "<ref name=“abbaye”/>|<ref name=\"abbaye\"/>|true",
        "<ref name=“a” group=b>|<ref name=\"a\" group=b>|true",
        "<ref name=„a”>|<ref name=\"a\">|false",
        "<ref name=«a»>|<ref name=\"a\">|false",
        "<ref group=“N”>|<ref group=\"N\">|true",
      })
  void suggestStraightQuotes(final String tag, final String replacement, final boolean automatic) {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(TITLE, "a" + tag + "text</ref> b");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 1, 1 + tag.length(), List.of(new Replacement(replacement, automatic))));
  }

  @DisplayName("should suggest straight quotes automatically only if the name keeps its content")
  @ParameterizedTest(name = "{0} (automatic: {1})")
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "<ref name=\"other\">other</ref>|true",
        "<ref name=\"a\">text</ref>|true",
        "<ref name=\"a\">other</ref>|false",
        "<ref name=\"a\" />|false",
        "<ref name=\" a \">other</ref>|false",
      })
  void suggestStraightQuotesForTakenName(final String otherRef, final boolean automatic) {
    // GIVEN
    final String tag = "<ref name=“a”>";
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(
            TITLE, "a" + tag + "text</ref> b <ref name=“a” /> c " + otherRef);

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .first()
        .isEqualTo(
            new CheckError(
                ALGORITHM,
                1,
                1 + tag.length(),
                List.of(new Replacement("<ref name=\"a\">", automatic))));
  }

  @DisplayName("should suggest balanced quotes for a broken reference group")
  @ParameterizedTest(name = "{0} -> {1} (automatic: {2})")
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "<ref group=\"grec>|<ref group=\"grec\">|true",
        "<ref name=\"a\" group=\"grec>|<ref name=\"a\" group=\"grec\">|true",
        "<ref group=grec\">|<ref group=\"grec\">|true",
        "<REF GROUP=\"grec>|<REF GROUP=\"grec\">|true",
        "<ref group=\"a:b>|<ref group=\"a:b\">|false",
      })
  void suggestBalancedQuotesForGroup(
      final String tag, final String replacement, final boolean automatic) {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(TITLE, "a" + tag + "text</ref> b");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 1, 1 + tag.length(), List.of(new Replacement(replacement, automatic))));
  }

  @DisplayName("should remove extra slashes or quotes before the end of a reference tag")
  @ParameterizedTest(name = "{0} -> {1} (automatic: {2})")
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "<ref name=\"philippe\" / />|<ref name=\"philippe\" />|true",
        "<ref name=\"x\"\" />|<ref name=\"x\" />|true",
        "<ref name=\"x\"//>|<ref name=\"x\" />|true",
        "<ref name=\"Le Soir\" '/>|<ref name=\"Le Soir\" />|true",
        "<ref name=\"x\" \">|<ref name=\"x\">|true",
        "<ref name=a group=\"b\"'>|<ref name=a group=\"b\">|true",
        "<ref name=\"n\"/ >|<ref name=\"n\">|false",
      })
  void removeExtraCharactersAtTagEnd(
      final String tag, final String replacement, final boolean automatic) {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(TITLE, "a" + tag + "text</ref> b");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 1, 1 + tag.length(), List.of(new Replacement(replacement, automatic))));
  }

  @DisplayName("should report without suggestion a broken reference name that can't be guessed")
  @ParameterizedTest(name = "{0}")
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "<ref name=\"\" />",
        "<ref name=\"a\"b:c\">",
        "<ref name=a\"b:c\">",
        "<ref name b:c>",
        "<ref name=\"\" group=\"a\">",
        "<ref group=\"a' />",
        "<ref group=\"a />",
      })
  void reportWithoutSuggestion(final String tag) {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(TITLE, "a" + tag + " b");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 1, 1 + tag.length(), List.of()));
  }

  @DisplayName("should report up to the line end or the next tag a reference name without end")
  @Test
  void reportUnclosedTag() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(
            TITLE, "<ref name=\"a\nb <ref name=\"c<br> <ref name=\"d");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 0, 9, List.of()),
            new CheckError(ALGORITHM, 15, 27, List.of()),
            new CheckError(ALGORITHM, 32, 41, List.of()));
  }

  @DisplayName("should report the enclosing reference tag of a reference name inside it")
  @Test
  void reportEnclosingReferenceTag() {
    // GIVEN
    final String brokenTag = "<ref n<ref name=\"a\" />";
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(TITLE, "b" + brokenTag + "ame=\"a\" /> c");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(new CheckError(ALGORITHM, 1, 1 + brokenTag.length(), List.of()));
  }

  @DisplayName("should not report correct tags and tags in ignored areas")
  @Test
  void ignoreCorrectTags() {
    // GIVEN
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis(
            TITLE,
            """
            <ref name="a">x</ref> <ref name=b/> <ref name='c' group=d>y</ref> <ref group="">
            <ref names="f> <references name> <span name> <span name=""> <refname="k> <ref>z</ref>
            <!-- <ref name="g> --> <nowiki><ref name="h></nowiki> <code><ref name="i></code>
            <ref name=\\"j\\"> <ref name="“l”"> <ref name=“> <ref name=l’m>
            <ref name="m" /> <ref name="o" > <ref name=p />
            """);

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a reference tag cut by the end of the text")
  @Test
  void ignoreTextEndingWithTagName() {
    // GIVEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(TITLE, "a <ref");

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }
}
