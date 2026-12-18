package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a524;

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
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm524Test {

  private static final int ALGORITHM = 524;
  private static final String IDENTICAL = "error_524_identical_frwiki";
  private static final String IGNORE = "error_524_ignore_frwiki";
  private static final String GENERAL_TEMPLATE_GROUPS = "general_template_groups";
  private static final String COMMENT = "Comment";
  private static final String DUPLICATE_ARGUMENT = "Duplicate argument";

  @Autowired private CheckAlgorithm524 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(), Map.of());
  }

  @DisplayName("should report an argument repeated with the same value")
  @Test
  void reportSameValue() {
    // GIVEN
    final String text = "{{Infobox|a= 1 |a=1}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int duplicate = text.lastIndexOf('|');
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                text.indexOf('|'),
                duplicate,
                CheckErrorStatus.ERROR,
                List.of(
                    new Information("Both values are equal"),
                    new Replacement("", true),
                    new Replacement("<!-- |a= 1 --> ", COMMENT, false)),
                List.of(new RelatedArea(duplicate, text.length() - 2, DUPLICATE_ARGUMENT))));
  }

  @DisplayName("should offer only a comment when values differ")
  @Test
  void reportDifferentValues() {
    // WHEN
    final List<CheckError> errors = analyze("{{Infobox|a=1|a=2}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::suggestions)
        .isEqualTo(
            List.of(
                new Information("Other value: 2"),
                new Replacement("<!-- |a=1 -->", COMMENT, false)));
  }

  @DisplayName("should offer to remove an empty argument")
  @Test
  void reportEmptyValue() {
    // WHEN
    final List<CheckError> errors = analyze("{{Infobox|a= |a=2}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::suggestions)
        .isEqualTo(List.of(new Information("Other value: 2"), new Replacement("", true)));
  }

  @DisplayName("should tell when the last value is empty")
  @Test
  void reportEmptyDuplicate() {
    // WHEN
    final List<CheckError> errors = analyze("{{Infobox|a=1|a=}}");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .extracting(CheckError::suggestions)
        .isEqualTo(
            List.of(
                new Information("Other value is empty"),
                new Replacement("<!-- |a=1 -->", COMMENT, false)));
  }

  @DisplayName("should report each argument overridden by the next one")
  @Test
  void reportSeveralDuplicates() {
    // GIVEN
    final String text = "{{Infobox|a=1|b=1|a=2|a=3}} {{Other|a=1}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int second = text.indexOf("|a=2");
    final int third = text.indexOf("|a=3");
    Assertions.assertThat(errors)
        .extracting(
            error -> text.substring(error.begin(), error.end()),
            error -> error.relatedAreas().getFirst().begin())
        .containsExactly(Assertions.tuple("|a=1", second), Assertions.tuple("|a=2", third));
  }

  @DisplayName("should not report distinct arguments")
  @Test
  void ignoreDistinctArguments() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "{{Infobox|a|b|3=c|A=1|a=1}} <pre>{{Infobox|a=1|a=1}}</pre>"
                + " <nowiki>{{Infobox|a=1|a=1}}</nowiki> {{#if:a|a|a}}");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should compare unnamed arguments by their position")
  @Test
  void reportUnnamedArguments() {
    // GIVEN
    final String text = "{{Infobox|a|1=a}} {{Infobox|a|b|1=a}} {{Infobox|a|2=b|1=a}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::suggestions)
        .containsExactly(
            List.of(new Information("Both values are equal"), new Replacement("", true)),
            List.of(new Information("Both values are equal"), new Replacement("", false)),
            List.of(new Information("Both values are equal"), new Replacement("", true)));
  }

  @DisplayName("should not remove automatically arguments whose name contains a digit or is empty")
  @Test
  void reportNamesNotAutomatic() {
    // WHEN
    final List<CheckError> errors = analyze("{{Infobox|a1=b|a1=b}} {{Infobox|=b|=b}}");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::suggestions)
        .containsExactly(
            List.of(
                new Information("Both values are equal"),
                new Replacement("", false),
                new Replacement("<!-- |a1=b -->", COMMENT, false)),
            List.of(new Information("Both values are equal"), new Replacement("", false)));
  }

  @DisplayName("should not remove automatically arguments after table syntax")
  @Test
  void reportAfterTableSyntax() {
    // WHEN
    final List<CheckError> errors =
        analyze("{{Infobox|b=|-|a=1|a=1}} {{Infobox|b=x{|y|a=1|a=1}} {{Infobox|a=1|a=1|b=|-}}");

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst().automatic())
        .containsExactly(false, false, true);
  }

  @DisplayName("should keep the line break of an argument on the template line")
  @Test
  void reportArgumentsOnSeveralLines() {
    // GIVEN
    final String text =
        "{{Infobox\n| a = 1 \n| a = 2\n}} {{Infobox|a=1  \n\u00A0 |a=2}} {{Infobox\n|a=1 |a=2}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(
            error -> text.substring(error.begin(), error.end()),
            error -> error.replacements().getFirst().text())
        .containsExactly(
            Assertions.tuple("| a = 1 \n", "<!-- | a = 1 --> \n"),
            Assertions.tuple("|a=1  ", "<!-- |a=1 -->  "),
            Assertions.tuple("|a=1 ", "<!-- |a=1 --> "));
  }

  @DisplayName("should read identical values and ignored values from legacy properties")
  @Test
  void readLegacyConfiguration() {
    // GIVEN
    givenConfiguration(
        Map.of(
            IDENTICAL,
            "+Biblio|langue,lang|en|en-GB|en-US",
            IGNORE,
            "Formule dentaire|description|oui\nTraduction|3|oldid"),
        Map.of(GENERAL_TEMPLATE_GROUPS, "Biblio|Ouvrage|Article"));
    final String text =
        "{{Ouvrage|lang=en|lang=en-GB}} {{Article|langue=en-US|langue=en}} {{ouvrage|lang=en|lang=fr}}"
            + " {{Ouvrage|langue=en|langue=en|language=en|language=en-GB}}"
            + " {{Formule dentaire|description=oui|description=non}}"
            + " {{Formule dentaire|description=non|description=oui}}"
            + " {{Traduction|en|Page|oldid|3=1234}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.suggestions().getFirst(), error -> error.replacements().size())
        .containsExactly(
            Assertions.tuple(new Information("Both values are identical"), 2),
            Assertions.tuple(new Information("Both values are identical"), 2),
            Assertions.tuple(new Information("Other value: fr"), 1),
            Assertions.tuple(new Information("Both values are equal"), 2),
            Assertions.tuple(new Information("Other value: en-GB"), 1),
            Assertions.tuple(new Information("Other value: non"), 2),
            Assertions.tuple(new Information("Other value: oui"), 1),
            Assertions.tuple(new Information("Other value: 1234"), 1));
  }

  @DisplayName("should read identical values and ignored values from YAML")
  @Test
  void readYamlConfiguration() {
    // GIVEN
    final String yaml =
        """
        identical:
          - group: Biblio
            template: Lien web
            parameters: [langue, lang]
            values: [en, en-GB]
        ignore:
          - template: Formule dentaire
            parameters: description
            values: [oui]
        """;
    givenYamlConfiguration(yaml, Map.of(GENERAL_TEMPLATE_GROUPS, "Biblio|Ouvrage"));
    final String text =
        "{{Ouvrage|lang=en|lang=en-GB}} {{Lien web|langue=en-GB|langue=en}}"
            + " {{Article|lang=en|lang=en-GB}} {{Formule dentaire|description=oui|description=non}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().size())
        .containsExactly(2, 2, 1, 2);
  }

  @DisplayName("should use only the YAML configuration when it exists")
  @Test
  void ignoreLegacyParametersWithYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(IGNORE, "Infobox|a|1", "error_524_prio_frwiki", "3"), Map.of(), "frwiki")
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse(
                        "ignore:\n  - template: Other\n    parameters: a\n    values: [1]"))));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, WPCleanerConfiguration.EMPTY);
    final String text = "{{Infobox|a=1|a=2}} {{Other|a=1|a=2}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().size())
        .containsExactly(1, 2);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Page", text));
  }

  private void givenConfiguration(
      final Map<String, String> checkWikiProperties, final Map<String, String> generalProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(checkWikiProperties, Map.of(), "frwiki"));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }

  private void givenYamlConfiguration(
      final String yaml, final Map<String, String> generalProperties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of("error_524_prio_frwiki", "3"), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }
}
