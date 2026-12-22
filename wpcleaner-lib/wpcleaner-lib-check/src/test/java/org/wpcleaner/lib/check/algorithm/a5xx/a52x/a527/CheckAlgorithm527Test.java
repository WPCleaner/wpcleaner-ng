package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a527;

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
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;

@CheckSpringBootTest
class CheckAlgorithm527Test {

  private static final int ALGORITHM = 527;
  private static final String FIRST_REFERENCE_LABEL = "First reference with this name";

  @Autowired private CheckAlgorithm527 algorithm;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenReferencesTemplates("Références|groupe,group");
  }

  @DisplayName("should report the later references having another content than the first one")
  @Test
  void reportDifferentContents() {
    // GIVEN
    final String first = "<ref name=\"a\">Livre A</ref>";
    final String second = "<ref name=\"a\">Livre B</ref>";
    final String third = "<ref name=\"a\">Livre A</ref>";
    final String text = "Texte" + first + " suite" + second + " fin" + third + ".";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, first, second, List.of(new Information("Other content: Livre A"))),
            error(text, first, third, List.of(new Information("Other content: Livre B"))));
  }

  @DisplayName("should list each other content once")
  @Test
  void listOtherContentsOnce() {
    // GIVEN
    final String first = "<ref name=\"a\">A</ref>";
    final String second = "<ref name=\"a\">B</ref>";
    final String third = "<ref name=\"a\">C</ref>";
    final String fourth = "<ref name=\"a\"> B</ref>";
    final String text = first + " " + second + " " + third + " " + fourth;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                first,
                second,
                List.of(new Information("Other content: A"), new Information("Other content: C"))),
            error(
                text,
                first,
                third,
                List.of(new Information("Other content: A"), new Information("Other content: B"))),
            error(
                text,
                first,
                fourth,
                List.of(new Information("Other content: A"), new Information("Other content: C"))));
  }

  @DisplayName("should trim the references differing only by their surrounding spaces")
  @Test
  void trimSurroundingSpaces() {
    // GIVEN
    final String first = "<ref name=\"a\"> Livre </ref>";
    final String second = "<ref name=\"a\">Livre</ref>";
    final String third = "<ref name=\"a\">Livre\n</ref>";
    final String text = "Texte" + first + " suite" + second + " fin" + third + ".";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            trimError(text, first, "<ref name=\"a\">Livre</ref>"),
            trimError(text, third, "<ref name=\"a\">Livre</ref>"));
  }

  @DisplayName("should not trim when contents differ")
  @Test
  void noTrimWhenContentsDiffer() {
    // GIVEN
    final String first = "<ref name=\"a\"> A </ref>";
    final String second = "<ref name=\"a\">B</ref>";
    final String text = first + second;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, first, second, List.of(new Information("Other content: A"))));
  }

  @DisplayName("should not report references with the same content")
  @Test
  void ignoreSameContents() {
    // GIVEN
    final String text = "<ref name=\"a\">Livre</ref> et <ref name=\"a\">Livre</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should not trim references with the same surrounding spaces")
  @Test
  void ignoreSameSurroundingSpaces() {
    // GIVEN
    final String text = "<ref name=\"a\"> Livre</ref> et <ref name=\"a\"> Livre</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore usages, empty references and unnamed references")
  @Test
  void ignoreReferencesWithoutContentOrName() {
    // GIVEN
    final String text =
        "<ref name=\"a\">Livre</ref><ref name=\"a\" /><ref name=\"a\"></ref>"
            + "<ref name=\"a\">  </ref><ref>Autre</ref><ref>Encore</ref><ref name=\"\">X</ref>"
            + "<ref name=\"\">Y</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should compare references of the same group only")
  @Test
  void separateGroups() {
    // GIVEN
    final String text =
        "<ref name=\"a\">A</ref><ref group=\"n\" name=\"a\">B</ref>"
            + "<ref group=\"n\" name=\"a\">B</ref><ref name=\"b\">A</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report references of the same group having different contents")
  @Test
  void reportDifferentContentsInGroup() {
    // GIVEN
    final String first = "<ref group=\"n\" name=\"a\">A</ref>";
    final String second = "<ref group=\"n\" name=\"a\">B</ref>";
    final String text = first + "<ref name=\"a\">C</ref>" + second;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, first, second, List.of(new Information("Other content: A"))));
  }

  @DisplayName("should use the group of the surrounding references tag")
  @Test
  void useGroupOfReferencesTag() {
    // GIVEN
    final String first = "<ref name=\"a\">A</ref>";
    final String second = "<ref name=\"a\">B</ref>";
    final String text = first + "<references group=\"n\">" + second + "</references>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report references in any namespace")
  @Test
  void reportInAnyNamespace() {
    // GIVEN
    final String first = "<ref name=\"a\">A</ref>";
    final String second = "<ref name=\"a\">B</ref>";
    final String text = first + second;

    // WHEN
    final List<CheckError> errors = analyze("Discussion:Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, first, second, List.of(new Information("Other content: A"))));
  }

  @DisplayName("should ignore references in nowiki and comments")
  @Test
  void ignoreIgnoredAreas() {
    // GIVEN
    final String text =
        "<ref name=\"a\">A</ref><nowiki><ref name=\"a\">B</ref></nowiki>"
            + "<!-- <ref name=\"a\">C</ref> -->";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private static CheckError error(
      final String text,
      final String first,
      final String reference,
      final List<? extends Suggestion> suggestions) {
    final int firstBegin = text.indexOf(first);
    final int begin = text.indexOf(reference, firstBegin + first.length());
    return new CheckError(
        ALGORITHM,
        begin,
        begin + reference.length(),
        CheckErrorStatus.ERROR,
        suggestions,
        List.of(new RelatedArea(firstBegin, firstBegin + first.length(), FIRST_REFERENCE_LABEL)));
  }

  private static CheckError trimError(
      final String text, final String reference, final String trimmed) {
    final int begin = text.indexOf(reference);
    return new CheckError(
        ALGORITHM,
        begin,
        begin + reference.length(),
        List.of(new Replacement(trimmed, "Trim text", true)));
  }

  private void givenReferencesTemplates(final String referencesTemplates) {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(
            Map.of("general_references_templates", referencesTemplates), Map.of()));
  }
}
