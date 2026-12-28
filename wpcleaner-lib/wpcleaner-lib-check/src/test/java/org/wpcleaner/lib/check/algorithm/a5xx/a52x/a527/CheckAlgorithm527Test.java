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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
            error(
                text,
                first,
                third,
                List.of(
                    new Replacement("<ref name=\"a\" />", false),
                    new Information("Other content: Livre B"))));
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
            new CheckError(
                ALGORITHM,
                text.indexOf(fourth),
                text.indexOf(fourth) + fourth.length(),
                CheckErrorStatus.ERROR,
                List.of(
                    new Replacement("<ref name=\"a\" />", false),
                    new Information("Other content: A"),
                    new Information("Other content: C")),
                List.of(
                    new RelatedArea(0, first.length(), FIRST_REFERENCE_LABEL),
                    new RelatedArea(
                        text.indexOf(second),
                        text.indexOf(second) + second.length(),
                        "Kept reference"))));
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

  @DisplayName(
      "should replace references differing only by the spacing of templates with short ones")
  @Test
  void shortenTemplateSpacingDifferences() {
    // GIVEN
    final String first =
        "<ref name=\":0\">{{Lien web|langue=fr|titre=Blabla|url=http://a.fr}}</ref>";
    final String second =
        "<ref name=\":0\">{{Lien web |langue=fr |titre=Blabla |url=http://a.fr }}</ref>";
    final String text = "Texte" + first + " suite" + second + ".";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(shortReferenceError(text, second, first, "<ref name=\":0\" />", true));
  }

  @DisplayName("should replace references differing by the order of parameters and template name")
  @Test
  void shortenTemplateOrderDifferences() {
    // GIVEN
    final String first = "<ref name=\"m\">{{article|nom=Montesano |prénom=Anthony}}</ref>";
    final String second = "<ref name=\"m\">{{Article|prénom=Anthony|nom=Montesano}}</ref>";
    final String third =
        "<ref name=\"m\">{{Article\n| prénom = Anthony\n| nom = Montesano\n}}</ref>";
    final String text = first + " suite" + second + " fin" + third;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            shortReferenceError(text, second, first, "<ref name=\"m\" />", true),
            shortReferenceError(text, third, first, "<ref name=\"m\" />", true));
  }

  @DisplayName("should keep the reference of the references tag when shortening references")
  @Test
  void keepReferenceInReferencesTag() {
    // GIVEN
    final String first = "<ref name=\"a\">{{Ouvrage|titre=Livre}}</ref>";
    final String second = "<ref name=\"a\">{{Ouvrage | titre = Livre }}</ref>";
    final String text = "Texte" + first + "\n<references>\n" + second + "\n</references>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(shortReferenceError(text, first, second, "<ref name=\"a\" />", true));
  }

  @DisplayName("should not shorten automatically a reference of the references tag")
  @Test
  void suggestShortReferenceInReferencesTag() {
    // GIVEN
    final String first = "<ref name=\"a\">{{Ouvrage|titre=Livre}}</ref>";
    final String second = "<ref name=\"a\">{{Ouvrage | titre = Livre }}</ref>";
    final String text = "<references>\n" + first + "\n" + second + "\n</references>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(shortReferenceError(text, second, first, "<ref name=\"a\" />", false));
  }

  @DisplayName("should not shorten automatically references in the user namespace")
  @Test
  void suggestShortReferenceInUserNamespace() {
    // GIVEN
    final String first = "<ref name=\"a\">{{Ouvrage|titre=Livre}}</ref>";
    final String second = "<ref name=\"a\">{{Ouvrage | titre = Livre }}</ref>";
    final String text = first + second;

    // WHEN
    final List<CheckError> errors = analyze("Utilisateur:Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(shortReferenceError(text, second, first, "<ref name=\"a\" />", false));
  }

  @DisplayName("should suggest shortening the references equivalent to another one among others")
  @Test
  void suggestShortReferenceForPartlyEquivalentReferences() {
    // GIVEN
    final String first = "<ref name=\"a\">{{Ouvrage|titre=Livre}}</ref>";
    final String second = "<ref name=\"a\">Autre livre</ref>";
    final String third = "<ref name=\"a\">{{Ouvrage | titre = Livre }}</ref>";
    final String text = first + second + third;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                first,
                second,
                List.of(
                    new Information("Other content: {{Ouvrage|titre=Livre}}"),
                    new Information("Other content: {{Ouvrage | titre = Livre }}"))),
            error(
                text,
                first,
                third,
                List.of(
                    new Replacement("<ref name=\"a\" />", false),
                    new Information("Other content: {{Ouvrage|titre=Livre}}"),
                    new Information("Other content: Autre livre"))));
  }

  @CsvSource(
      delimiter = ';',
      value = {
        "{{Lang|en|text}};{{Lang|en| text}}",
        "{{Ouvrage|titre=Livre}} p. 3;{{Ouvrage| titre=Livre}} p. 4",
        "{{Ouvrage|titre=Livre|titre=Livre}};{{Ouvrage| titre=Livre|titre=Livre}}",
        "{{Ouvrage|titre=Livre|page=}};{{Ouvrage| titre=Livre}}",
        "{{Ouvrage|titre={{Lang|en|text=A}}}};{{Ouvrage| titre={{Lang|en| text=A}}}}",
        "{{Ouvrage|titre=Livre}};{{Article|titre=Livre}}"
      })
  @DisplayName("should not shorten references whose templates are not equivalent")
  @ParameterizedTest
  void reportNonEquivalentTemplates(final String firstContent, final String secondContent) {
    // GIVEN
    final String first = "<ref name=\"a\">" + firstContent + "</ref>";
    final String second = "<ref name=\"a\">" + secondContent + "</ref>";
    final String text = first + second;

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, first, second, List.of(new Information("Other content: " + firstContent))));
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

  private static CheckError shortReferenceError(
      final String text,
      final String reference,
      final String kept,
      final String shortReference,
      final boolean automatic) {
    final int begin = text.indexOf(reference);
    final int keptBegin = text.indexOf(kept);
    return new CheckError(
        ALGORITHM,
        begin,
        begin + reference.length(),
        CheckErrorStatus.ERROR,
        List.of(new Replacement(shortReference, automatic)),
        List.of(new RelatedArea(keptBegin, keptBegin + kept.length(), "Kept reference")));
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
