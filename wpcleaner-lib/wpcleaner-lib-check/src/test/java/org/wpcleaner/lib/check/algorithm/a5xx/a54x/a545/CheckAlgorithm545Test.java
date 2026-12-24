package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a545;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm545Test {

  private static final int ALGORITHM = 545;
  private static final String TEMPLATES =
      """
      +Biblio|accessdate, access-date,author|Use French
      +Biblio|year
      +Biblio|author
      Biblio|empty|
      Références|1,2,colwidth|Use size
      """;
  private static final String RENAMINGS =
      """
      +Biblio|accessdate,access-date|consulté le
      +Biblio|author|auteur
      +Biblio|unknown|inconnu
      """;
  private static final String VALUES =
      """
      Références|1|1|taille|72
      Références|colwidth|20em|colwidth|20
      Références|2|3|taille|
      Références|colwidth|30em|colwidth|30em
      Références|colwidth|15em||15
      """;
  private static final String COMMENT = "Comment";
  private static final String DELETE = "Delete parameter";

  @Autowired private CheckAlgorithm545 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        new WPCleanerConfiguration(Map.of("general_template_groups", "Biblio|Ouvrage"), Map.of()));
    givenLegacyConfiguration(TEMPLATES, RENAMINGS, VALUES);
  }

  @DisplayName("should rename a deprecated parameter of a template of a group")
  @Test
  void renameParameter() {
    // GIVEN
    final String text = "{{ouvrage| accessdate =  2 |title=x}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "| accessdate =  2 ",
                new Information("Use French"),
                new Replacement("| consulté le =  2 ", "Replace by consulté le=2", true),
                delete("", false),
                comment("<!-- | accessdate =  2 --> ")));
  }

  @DisplayName("should not report other templates, parameters or names with another case")
  @Test
  void ignoreOtherParameters() {
    // WHEN
    final List<CheckError> errors =
        analyze("{{Autre|year=1}} {{Ouvrage|Year=1|consulté le=2|unknown=3|empty=4}} [[year]]");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should offer only deletion and comment without any replacement")
  @Test
  void reportWithoutReplacement() {
    // GIVEN
    final String text = "{{Ouvrage|year=2000}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "|year=2000", delete("", false), comment("<!-- |year=2000 -->")));
  }

  @DisplayName("should delete automatically an empty parameter")
  @Test
  void deleteEmptyParameter() {
    // GIVEN
    final String text = "{{Ouvrage|year= }}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "|year= ", delete("", true)));
  }

  @DisplayName("should rename automatically an empty parameter rather than delete it")
  @Test
  void renameEmptyParameter() {
    // GIVEN
    final String text = "{{Ouvrage|author=}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "|author=",
                new Information("Use French"),
                new Replacement("|auteur=", "Replace by auteur=", true),
                delete("", false)));
  }

  @DisplayName("should not delete automatically an empty parameter defined twice")
  @Test
  void keepRepeatedEmptyParameter() {
    // WHEN
    final List<CheckError> errors = analyze("{{Ouvrage|year=2000|year=}}");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::automaticReplacement)
        .allMatch(Optional::isEmpty);
  }

  @DisplayName("should delete automatically a parameter redundant with the new one")
  @Test
  void deleteRedundantParameter() {
    // GIVEN
    final String text = "{{Ouvrage|author=A |auteur=A}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "|author=A ",
                new Information("Use French"),
                new Replacement("|auteur=A ", "Replace by auteur=A", false),
                delete("", true),
                comment("<!-- |author=A --> ")));
  }

  @DisplayName("should change nothing automatically when the new parameter has another value")
  @Test
  void keepConflictingParameter() {
    // WHEN
    final List<CheckError> errors = analyze("{{Ouvrage|author=A|auteur=B}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::automaticReplacement)
        .isEqualTo(Optional.empty());
  }

  @DisplayName("should not rename automatically two parameters to the same one")
  @Test
  void keepParametersWithSameNewName() {
    // WHEN
    final List<CheckError> errors = analyze("{{Ouvrage|accessdate=1|access-date=2}}");

    // THEN
    Assertions.assertThat(errors)
        .hasSize(2)
        .extracting(CheckError::automaticReplacement)
        .allMatch(Optional::isEmpty);
  }

  @DisplayName("should not apply automatically any change outside articles")
  @Test
  void nothingAutomaticOutsideArticles() {
    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(
            PageAnalysisTestFactory.createPageAnalysis("User:Lyon", "{{Ouvrage|author=A|year=}}"));

    // THEN
    Assertions.assertThat(errors)
        .hasSize(2)
        .extracting(CheckError::automaticReplacement)
        .allMatch(Optional::isEmpty);
  }

  @DisplayName("should replace the value of an unnamed parameter by a named one")
  @Test
  void replaceValue() {
    // GIVEN
    final String text = "{{Références| 1 }}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "| 1 ",
                new Information("Use size"),
                new Replacement("| taille=72 ", "Replace by taille=72", true),
                delete("", false),
                comment("<!-- | 1 --> ")));
  }

  @DisplayName("should replace the value of a parameter keeping its name")
  @Test
  void replaceValueKeepingName() {
    // GIVEN
    final String text = "{{Références|colwidth=20em}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::replacements)
        .isEqualTo(
            List.of(
                new Replacement("|colwidth=20", "Replace by colwidth=20", true),
                delete("", false),
                comment("<!-- |colwidth=20em -->")));
  }

  @DisplayName("should not replace a value not configured")
  @Test
  void keepOtherValue() {
    // WHEN
    final List<CheckError> errors = analyze("{{Références|colwidth=40em}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::replacements)
        .isEqualTo(List.of(delete("", false), comment("<!-- |colwidth=40em -->")));
  }

  @DisplayName("should not change a parameter followed by other unnamed parameters")
  @Test
  void keepUnnamedParameterPositions() {
    // GIVEN
    final String text = "{{Références|a|x=y|3}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).hasSize(2);
    Assertions.assertThat(errors.getFirst())
        .isEqualTo(error(text, "|a", new Information("Use size")));
    Assertions.assertThat(errors.getLast().replacements())
        .first()
        .isEqualTo(new Replacement("|taille=", "Replace by taille=", true));
  }

  @DisplayName("should not delete automatically a parameter replaced by itself")
  @Test
  void keepParameterReplacedByItself() {
    // WHEN
    final List<CheckError> errors = analyze("{{Références|colwidth=30em}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::replacements)
        .isEqualTo(
            List.of(
                new Replacement("|colwidth=30em", "Replace by colwidth=30em", true),
                delete("", false),
                comment("<!-- |colwidth=30em -->")));
  }

  @DisplayName("should not delete automatically a repeated parameter replaced by itself")
  @Test
  void keepRepeatedParameterReplacedByItself() {
    // WHEN
    final List<CheckError> errors = analyze("{{Références|colwidth=30em|colwidth=30em}}");

    // THEN
    Assertions.assertThat(errors)
        .hasSize(2)
        .extracting(CheckError::automaticReplacement)
        .allMatch(Optional::isEmpty);
  }

  @DisplayName("should change a named parameter followed by unnamed parameters")
  @Test
  void changeNamedParameterBeforeUnnamedOnes() {
    // WHEN
    final List<CheckError> errors = analyze("{{Ouvrage|year=1|x}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::replacements)
        .isEqualTo(List.of(delete("", false), comment("<!-- |year=1 -->")));
  }

  @DisplayName("should ignore a value replacement without new name")
  @Test
  void ignoreValueReplacementWithoutName() {
    // WHEN
    final List<CheckError> errors = analyze("{{Références|colwidth=15em}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::replacements)
        .isEqualTo(List.of(delete("", false), comment("<!-- |colwidth=15em -->")));
  }

  @DisplayName("should not rename a parameter whose name is split by a comment")
  @Test
  void keepNameWithComment() {
    // WHEN
    final List<CheckError> errors = analyze("{{Ouvrage|auth<!---->or=A}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::replacements)
        .isEqualTo(List.of(delete("", false), comment("<!-- |auth< !---- >or=A -->")));
  }

  @DisplayName("should keep the line break ending a deleted parameter")
  @Test
  void keepLineBreakWhenDeleting() {
    // WHEN
    final List<CheckError> errors = analyze("{{Ouvrage|title=x |year=1\n |a=b}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::replacements)
        .isEqualTo(List.of(delete("\n ", false), comment("<!-- |year=1 -->\n ")));
  }

  @DisplayName("should not keep the line break when the parameter starts a line")
  @Test
  void removeWholeLineWhenDeleting() {
    // WHEN
    final List<CheckError> errors = analyze("{{Ouvrage\n |year=1\n}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::replacements)
        .isEqualTo(List.of(delete("", false), comment("<!-- |year=1 -->\n")));
  }

  @DisplayName("should keep the trailing comments out of the comment")
  @Test
  void commentBeforeTrailingComments() {
    // WHEN
    final List<CheckError> errors = analyze("{{Ouvrage|year=1 <!-- a --> <!-- b -->\n}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::replacements)
        .asInstanceOf(InstanceOfAssertFactories.list(Replacement.class))
        .last()
        .isEqualTo(comment("<!-- |year=1 --> <!-- a --> <!-- b -->\n"));
  }

  @DisplayName("should report nothing without configuration")
  @Test
  void reportNothingWithoutConfiguration() {
    // GIVEN
    givenLegacyConfiguration("", RENAMINGS, VALUES);

    // WHEN
    final List<CheckError> errors = analyze("{{Ouvrage|author=A}}");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should use the template groups of the error")
  @Test
  void useLegacyTemplateGroups() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
            Map.of(
                "error_545_template_groups_frwiki", "Track|Tracklist",
                "error_545_templates_frwiki", "+Track|writer"),
            Map.of(),
            "frwiki"));

    // WHEN
    final List<CheckError> errors = analyze("{{Tracklist|writer=A}}");

    // THEN
    Assertions.assertThat(errors).hasSize(1);
  }

  @DisplayName("should use the YAML configuration instead of the legacy one")
  @Test
  void useYamlConfiguration() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_545_templates_frwiki", TEMPLATES), Map.of(), "frwiki")
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse(
                        """
                        template_groups:
                          Track: [Tracklist]
                        templates:
                          - group: Track
                            parameters: [writer, 1]
                            explanation: Old
                          - template: Single
                            parameters: length
                        replace_parameters:
                          - template: Single
                            parameters: [length]
                            new_name: duration
                        replace_values:
                          - group: Track
                            parameters: [1]
                            value: 2
                            new_name: size
                            new_value: 36
                        """))));
    final String text = "{{Ouvrage|year=1}}{{Tracklist|2}}{{Single|length=3}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::automaticReplacement)
        .containsExactly(
            Optional.of(new Replacement("|size=36", "Replace by size=36", true)),
            Optional.of(new Replacement("|duration=3", "Replace by duration=3", true)));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Lyon", text));
  }

  private static Replacement delete(final String text, final boolean automatic) {
    return new Replacement(text, DELETE, automatic);
  }

  private static Replacement comment(final String text) {
    return new Replacement(text, COMMENT, false);
  }

  private static CheckError error(
      final String text, final String match, final Suggestion... suggestions) {
    final int begin = text.indexOf(match);
    return new CheckError(ALGORITHM, begin, begin + match.length(), List.of(suggestions));
  }

  private void givenLegacyConfiguration(
      final String templates, final String renamings, final String values) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
            Map.of(
                "error_545_prio_frwiki", "3",
                "error_545_templates_frwiki", templates,
                "error_545_replace_parameters_frwiki", renamings,
                "error_545_replace_values_frwiki", values),
            Map.of(),
            "frwiki"));
  }
}
