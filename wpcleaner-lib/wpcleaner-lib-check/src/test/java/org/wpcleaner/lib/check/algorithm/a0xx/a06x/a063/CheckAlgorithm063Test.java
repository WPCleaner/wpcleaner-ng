package org.wpcleaner.lib.check.algorithm.a0xx.a06x.a063;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;

@CheckSpringBootTest
class CheckAlgorithm063Test {

  private static final int ALGORITHM = 63;
  private static final String TITLE = "Lyon";
  private static final String REF = "<ref>";
  private static final String REF_END = "</ref>";
  private static final String SMALL = "<small>";
  private static final String SMALL_END = "</small>";
  private static final String SUP = "<sup>";
  private static final String SUP_END = "</sup>";

  @Autowired private CheckAlgorithm063 algorithm;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of());
  }

  @DisplayName("should report a reference containing small text")
  @Test
  void reportSmallInReference() {
    // GIVEN
    final String text = "Texte<ref>Source <small>petit</small></ref> fin";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text.indexOf(REF), text.indexOf(" fin")));
  }

  @DisplayName("should report small text inside sub or sup")
  @Test
  void reportSmallInSubOrSup() {
    // GIVEN
    final String text = "a<sub><small>b</small></sub> c<sup>d <small>e</small></sup>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(1, text.indexOf(" c")), error(text.indexOf(SUP), text.length()));
  }

  @DisplayName("should report small text containing sub or sup")
  @Test
  void reportSubOrSupInSmall() {
    // GIVEN
    final String text = "a<small>19<sup>e</sup> siècle</small> b<small><sub>1A</sub></small>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(1, text.indexOf(" b")), error(text.lastIndexOf(SMALL), text.length()));
  }

  @DisplayName("should report small text once when it contains several sub or sup")
  @Test
  void reportSmallOnceWithSeveralSubOrSup() {
    // GIVEN
    final String text = "<small>H<sub>2</sub>O, 19<sup>e</sup></small>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(0, text.length()));
  }

  @DisplayName("should not report sub or sup in a reference inside small text")
  @Test
  void ignoreSubOrSupInReferenceInsideSmall() {
    // GIVEN
    final String text = "<small>a<ref>19<sup>e</sup></ref></small> <sup>b</sup><small>c</small>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report the surrounding element once when it contains several small tags")
  @Test
  void reportSurroundingOnce() {
    // GIVEN
    final String text = "<ref><small>a</small> <small>b</small><small/></ref>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(0, text.length()));
  }

  @DisplayName("should report a self-closing small tag inside ref, sub or sup")
  @Test
  void reportSelfClosingSmall() {
    // GIVEN
    final String text = "a<sup>b<small/></sup>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(1, text.length()));
  }

  @DisplayName("should report the closest surrounding element")
  @Test
  void reportClosestSurrounding() {
    // GIVEN
    final String text = "<sup>a <ref>b <small>c</small></ref></sup>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text.indexOf(REF), text.indexOf(SUP_END)));
  }

  @DisplayName("should report only the unmatched small tags")
  @Test
  void reportUnmatchedSmall() {
    // GIVEN
    final String text = "<sup>a</small></sup> <ref>b <small>c</ref>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    final int smallEndBegin = text.indexOf(SMALL_END);
    final int smallBegin = text.indexOf(SMALL);
    Assertions.assertThat(errors)
        .containsExactly(
            error(smallEndBegin, smallEndBegin + SMALL_END.length()),
            error(smallBegin, smallBegin + SMALL.length()));
  }

  @DisplayName("should not report small text outside ref, sub and sup")
  @Test
  void ignoreSmallOutside() {
    // GIVEN
    final String text = "<small>a</small> <ref>b</ref> <sup>c</sup> <span><small>d</small></span>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should offer to remove small, sub or sup tags filled by a reference")
  @Test
  void reportReferenceInSmall() {
    // GIVEN
    final String text = "a<small><ref>b</ref></small> c<sup><ref name=\"d\"/></sup>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                1,
                text.indexOf(" c"),
                new Replacement("<ref>b</ref>", "Remove <small> tags", true)),
            error(
                text.indexOf(SUP),
                text.length(),
                new Replacement("<ref name=\"d\"/>", "Remove <sup> tags", true)));
  }

  @DisplayName("should offer to remove small tags around references and configured separators")
  @Test
  void reportReferenceGroupInSmall() {
    // GIVEN
    givenConfiguration(
        Map.of("general_ref_separator", "{{,}}", "general_ref_other_separators", ",\n{{-}}"));
    final String group =
        "<ref name=\"a\"/>{{,}} <ref>b</ref> , <ref name=\"c\"/>{{-}}<ref name=\"d\"/>";
    final String text = "x<small>" + group + "</small>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(1, text.length(), new Replacement(group, "Remove <small> tags", true)));
  }

  @DisplayName("should offer to remove small tags around a reference with spaces")
  @Test
  void reportReferenceWithSpacesInSmall() {
    // GIVEN
    final String text = "x<small> <ref name=RNE/>\n</small>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                1, text.length(), new Replacement("<ref name=RNE/>", "Remove <small> tags", true)));
  }

  @DisplayName("should offer to remove manually tags with a style around references")
  @Test
  void reportReferenceInStyledTag() {
    // GIVEN
    final String text = "x<sub style=\"font-size:1.25em;\"><ref>a</ref></sub>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(1, text.length(), new Replacement("<ref>a</ref>", "Remove <sub> tags", false)));
  }

  @DisplayName("should not report references with separators not configured or misplaced")
  @Test
  void ignoreReferencesWithOtherSeparators() {
    // GIVEN
    givenConfiguration(Map.of("general_ref_separator", "{{,}}"));
    final String text =
        "<small><ref name=\"a\"/>;<ref name=\"b\"/></small>"
            + " <small>{{,}}<ref name=\"a\"/></small> <small><ref name=\"a\"/>{{,}}</small>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report a reference sharing small text with other text")
  @Test
  void ignoreReferenceWithMargin() {
    // GIVEN
    final String text = "<small>a<ref>b</ref></small> <small><ref>c</ref> d</small>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report without fix a reference ending after the small tag")
  @Test
  void reportOverlappingReference() {
    // GIVEN
    final String text = "<small><ref>a</small>b</ref>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(0, text.indexOf(SMALL_END) + SMALL_END.length()));
  }

  @DisplayName("should not report a reference ending after the small tag and starting with margin")
  @Test
  void ignoreOverlappingReferenceWithMargin() {
    // GIVEN
    final String text = "<small>x<ref>a</small>b" + REF_END;

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report pages in talk namespaces")
  @Test
  void ignoreTalkPages() {
    // GIVEN
    final String text = "<ref><small>a</small></ref>";

    // WHEN
    final List<CheckError> errors = analyze("Discussion utilisateur:Lyon", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not report tags inside comments or nowiki")
  @Test
  void ignoreCommentsAndNowiki() {
    // GIVEN
    final String text =
        "<!-- <ref><small>a</small></ref> --><nowiki><sup><small>b</small></sup></nowiki>";

    // WHEN
    final List<CheckError> errors = analyze(TITLE, text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private void givenConfiguration(final Map<String, String> generalProperties) {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }

  private List<CheckError> analyze(final String title, final String text) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(title, text);
    return algorithm.analyze(analysis);
  }

  private static CheckError error(
      final int begin, final int end, final Replacement... replacements) {
    return new CheckError(ALGORITHM, begin, end, List.of(replacements));
  }
}
