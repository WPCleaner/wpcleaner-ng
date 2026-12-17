package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a521;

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
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm521Test {

  private static final int ALGORITHM = 521;
  private static final String TEMPLATES = "error_521_templates_frwiki";
  private static final String MONTHS = "error_521_months_frwiki";
  private static final String TEMPLATE_GROUPS = "error_521_template_groups_frwiki";
  private static final String ENGLISH_MONTHS =
      "January\nFebruary\nMarch\nApril\nMay\nJune\nJuly\nAugust\nSeptember\nOctober\nNovember\nDecember\nJan\nJun";

  @Autowired private CheckAlgorithm521 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of(), Map.of());
  }

  @DisplayName("should report nothing without configured templates")
  @Test
  void ignoreWithoutConfiguration() {
    // WHEN
    final List<CheckError> errors = analyze("{{Cite web|date=12/31/2020}}");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report the trimmed value of a date with none of the formats")
  @Test
  void reportDateWithWrongFormat() {
    // GIVEN
    givenConfiguration(
        Map.of(TEMPLATES, "Cite web|date|yyyy-MM-dd|d MMMM yyyy", MONTHS, ENGLISH_MONTHS),
        Map.of());
    final String text =
        "{{Cite web|date= 12/31/2020 |access-date=12/31/2020}} {{Cite news|date=12/31/2020}}"
            + " {{Cite web|date=2020-12-31}} {{cite web|date=1 May 2020}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final int begin = text.indexOf("12/31/2020");
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                begin,
                begin + "12/31/2020".length(),
                List.of(new Information("yyyy-MM-dd"), new Information("d MMMM yyyy"))));
  }

  @DisplayName("should check unnamed parameters by their position")
  @Test
  void checkUnnamedParameters() {
    // GIVEN
    givenConfiguration(Map.of(TEMPLATES, "Date|2|yyyy"), Map.of());
    final String text = "{{Date|2020|2020}} {{Date|2020|c.}} {{Date|2020|2=c.}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.indexOf("c.}}"), text.lastIndexOf("c.}}"));
  }

  @DisplayName("should accept days and months with one or two digits according to the format")
  @Test
  void checkDayAndMonthDigits() {
    // GIVEN
    givenConfiguration(Map.of(TEMPLATES, "Date|short|d/M|\nDate|padded|dd/MM"), Map.of());
    final String text =
        "{{Date|short=1/2|short=31/12|short=01/2|short=1/02|short=123/1|short=99999999999/1|short=32/1|short=0/1"
            + "|short=1/13|padded=01/02|padded=1/02|padded=01/2|padded=00/01|padded=01/13}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> text.substring(error.begin(), error.end()))
        .containsExactly(
            "01/2",
            "1/02",
            "123/1",
            "99999999999/1",
            "32/1",
            "0/1",
            "1/13",
            "1/02",
            "01/2",
            "00/01",
            "01/13");
  }

  @DisplayName("should accept years with two digits or without a leading zero")
  @Test
  void checkYearDigits() {
    // GIVEN
    givenConfiguration(Map.of(TEMPLATES, "Date|short|yy\nDate|long|yyyy"), Map.of());
    final String text =
        "{{Date|short=20|short=2020|short=2|long=2020|long=476|long=0476|long=20201|long=99999999999}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> text.substring(error.begin(), error.end()))
        .containsExactly("2020", "2", "0476", "20201", "99999999999");
  }

  @DisplayName("should accept the longest month name")
  @Test
  void checkMonthNames() {
    // GIVEN
    givenConfiguration(
        Map.of(TEMPLATES, "Date|date|MMM yyyy|MMMyyyy", MONTHS, "Jan\nJun\nJanuary\nJune"),
        Map.of());
    final String text = "{{Date|date=June 2020|date=Jan 2020|date=January2020|date=Juin 2020}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> text.substring(error.begin(), error.end()))
        .containsExactly("Juin 2020");
  }

  @DisplayName("should not accept a number for a month name")
  @Test
  void rejectNumberForMonthName() {
    // GIVEN
    givenConfiguration(Map.of(TEMPLATES, "Date|date|MMM yyyy", MONTHS, ENGLISH_MONTHS), Map.of());

    // WHEN
    final List<CheckError> errors = analyze("{{Date|date=12 2020}}");

    // THEN
    Assertions.assertThat(errors).hasSize(1);
  }

  @DisplayName("should match quoted text, quotes and other characters literally")
  @Test
  void checkLiterals() {
    // GIVEN
    givenConfiguration(Map.of(TEMPLATES, "Date|date|'year' yyyy|yyyy''s|yyyy-x"), Map.of());
    final String text =
        "{{Date|date=year 2020|date=2020's|date=2020-x|date=yyyy 2020|date=2020s|date=2020-y}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> text.substring(error.begin(), error.end()))
        .containsExactly("yyyy 2020", "2020s", "2020-y");
  }

  @DisplayName("should ignore formats that cannot be parsed")
  @Test
  void ignoreInvalidFormats() {
    // GIVEN
    givenConfiguration(Map.of(TEMPLATES, "Date|date|'yyyy|{{Circa|{{Circa}yyyy|yyyy"), Map.of());

    // WHEN
    final List<CheckError> errors = analyze("{{Date|date='2020}}");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::suggestions)
        .containsExactly(List.of(new Information("yyyy")));
  }

  @DisplayName("should match templates at their place in the format")
  @Test
  void checkTemplates() {
    // GIVEN
    givenConfiguration(Map.of(TEMPLATES, "Date|date|{{ circa }}yyyy"), Map.of());
    final String text =
        "{{Date|date={{Circa}}2020|date={{circa|x}}2020|date={{Other}}2020|date=2020{{Circa}}}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> text.substring(error.begin(), error.end()))
        .containsExactly("{{Other}}2020", "2020{{Circa}}");
  }

  @DisplayName("should skip comments and references, and ignore values without a date")
  @Test
  void skipCommentsAndReferences() {
    // GIVEN
    givenConfiguration(Map.of(TEMPLATES, "Date|date|yyyy-MM"), Map.of());
    final String text =
        "{{Date|date=2020<!-- c -->-<ref>Source</ref>12<ref name=\"a\" /> <!-- d -->|date=<!-- c --> <!-- d --> "
            + "|date=2020-12 x}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> text.substring(error.begin(), error.end()))
        .containsExactly("2020-12 x");
  }

  @DisplayName("should report a value ending before the end of the format")
  @Test
  void reportIncompleteDate() {
    // GIVEN
    givenConfiguration(Map.of(TEMPLATES, "Date|date|yyyy-MM"), Map.of());

    // WHEN
    final List<CheckError> errors = analyze("{{Date|date=2020-}}");

    // THEN
    Assertions.assertThat(errors).hasSize(1);
  }

  @DisplayName("should merge the formats of the lines for the same template and parameter")
  @Test
  void mergeFormats() {
    // GIVEN
    givenConfiguration(Map.of(TEMPLATES, "Date|date|yyyy\ndate|date|yyyy-MM"), Map.of());

    // WHEN
    final List<CheckError> errors = analyze("{{Date|date=2020-12}} {{Date|date=Dec}}");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::suggestions)
        .containsExactly(List.of(new Information("yyyy"), new Information("yyyy-MM")));
  }

  @DisplayName("should read templates from legacy groups and general groups")
  @Test
  void readLegacyTemplateGroups() {
    // GIVEN
    givenConfiguration(
        Map.of(
            TEMPLATES, "Date,+Citations,+General|date|yyyy",
            TEMPLATE_GROUPS, "Citations|Cite web|Cite news"),
        Map.of("general_template_groups", "General|Cite book"));
    final String text =
        "{{Date|date=c.}} {{Cite web|date=c.}} {{Cite news|date=c.}} {{Cite book|date=c.}}"
            + " {{Cite journal|date=c.}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).hasSize(4);
  }

  @DisplayName("should read templates, groups, parameters, formats and months from YAML")
  @Test
  void readYamlConfiguration() {
    // GIVEN
    final String yaml =
        """
        templates:
          - template: Date
            group: Citations
            parameters: [date, access-date]
            formats: [d MMMM yyyy]
          - template: [Year, "Other"]
            parameters: 1
            formats: [yyyy]
          - template: Ignored
            parameters: date
        template_groups:
          Citations: [Cite web]
        months: [January, May]
        """;
    givenYamlConfiguration(yaml, Map.of("general_template_groups", "Citations|Cite news"));
    final String text =
        "{{Date|date=1 May 2020|access-date=1 June 2020}} {{Cite web|date=1 May 2020|date=2020}}"
            + " {{Cite news|date=2020}} {{Year|2020|c.}} {{Other|c.}} {{Ignored|date=c.}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> text.substring(error.begin(), error.end()))
        .containsExactly("1 June 2020", "2020", "2020", "c.");
  }

  @DisplayName("should use only the YAML configuration when it exists")
  @Test
  void ignoreLegacyParametersWithYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(TEMPLATES, "Date|date|yyyy", "error_521_prio_frwiki", "3"),
                Map.of(),
                "frwiki")
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse(
                        "templates:\n  - template: Year\n    parameters: date\n    formats: [yyyy]"))));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, WPCleanerConfiguration.EMPTY);
    final String text = "{{Date|date=c.}} {{Year|date=c.}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin)
        .containsExactly(text.lastIndexOf("c."));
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
        CheckWikiConfiguration.of(Map.of("error_521_prio_frwiki", "3"), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
  }
}
