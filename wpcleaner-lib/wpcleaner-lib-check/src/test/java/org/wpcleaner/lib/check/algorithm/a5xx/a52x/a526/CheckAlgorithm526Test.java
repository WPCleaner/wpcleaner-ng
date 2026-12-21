package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a526;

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
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm526Test {

  private static final int ALGORITHM = 526;
  private static final String HELP_TEMPLATE = "{{Fix|date=1}}";
  private static final String HELP_LABEL = "Mark as link to fix";
  private static final String LEGACY_HELP = HELP_LABEL + "|" + HELP_TEMPLATE;

  @Autowired private CheckAlgorithm526 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report a year linked to another year and suggest the three fixes")
  @Test
  void reportYearLinkedToAnotherYear() {
    // GIVEN
    final String text = "a [[1985|2005]] b";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "[[1985|2005]]", suggestion("[[1985]]"), suggestion("[[2005]]")));
  }

  @DisplayName("should report links with a colon, a trailing target and a trailing separator")
  @Test
  void reportVariantsOfLinks() {
    // GIVEN
    final String text = "[[:1985|2005]] [[1985 (film)|2005. ]] [[1985 film|2005]]";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "[[:1985|2005]]", suggestion("[[:1985|1985]]"), suggestion("[[2005]]")),
            error(
                text,
                "[[1985 (film)|2005. ]]",
                suggestion("[[1985 (film)]]. "),
                suggestion("[[2005]]. ")),
            error(text, "[[1985 film|2005]]", suggestion("[[1985 film]]"), suggestion("[[2005]]")));
  }

  @DisplayName("should not report links that are not a year linked to a different year")
  @Test
  void ignoreOtherLinks() {
    // GIVEN
    final String text =
        "[[1985]] [[1985|1985]] [[Paris|2005]] [[1985|Paris]] [[1985|2005 AD]] [[1985a|2005]]"
            + " [[1985 film 2|2005]] [[1985#year|2005]] [[1985|0000]] [[0000|2005]]"
            + " [[85|86]] [[12345|12346]] [[1985|20x5]] [[1985|]]";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report close years by default and ignore them with the thresholds")
  @Test
  void reportCloseYears() {
    // GIVEN
    final String text = "[[2005|2006]] [[2006|2005]] [[2005|2007]] [[2007|2005]]";

    // WHEN
    final List<CheckError> defaultErrors = analyze("Paris", text);
    givenLegacyConfiguration(
        Map.of("error_526_min_above_frwiki", "2", "error_526_min_below_frwiki", "2"));
    final List<CheckError> thresholdErrors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(defaultErrors).hasSize(4);
    Assertions.assertThat(thresholdErrors)
        .containsExactly(
            error(text, "[[2005|2007]]", suggestion("[[2005]]"), suggestion("[[2007]]")),
            error(text, "[[2007|2005]]", suggestion("[[2007]]"), suggestion("[[2005]]")));
  }

  @DisplayName("should read the lengths of the years from legacy properties")
  @Test
  void readLengthsFromLegacyProperties() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of("error_526_min_length_frwiki", "2", "error_526_max_length_frwiki", "5"));
    final String text = "[[85|86]] [[12345|12346]] [[1|2]] [[123456|123457]]";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> text.substring(error.begin(), error.end()))
        .containsExactly("[[85|86]]", "[[12345|12346]]");
  }

  @DisplayName("should read the thresholds and lengths from YAML, replacing legacy properties")
  @Test
  void readSettingsFromYaml() {
    // GIVEN
    final String yaml =
        """
        min_length:
          - 2
        max_length:
          - 2
        min_below:
          - 5
        min_above:
          - 5
        """;
    givenYamlConfiguration(Map.of("error_526_max_length_frwiki", "4"), yaml);
    final String text = "[[85|90]] [[85|86]] [[1985|1990]]";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> text.substring(error.begin(), error.end()))
        .containsExactly("[[85|90]]");
  }

  @DisplayName("should keep the text after the year and move it after the link")
  @Test
  void keepTextAfterYear() {
    // GIVEN
    final String text = "[[1985|2005,]]x [[1985|2005 ;]]";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "[[1985|2005,]]", suggestion("[[1985]],"), suggestion("[[2005]],")),
            error(text, "[[1985|2005 ;]]", suggestion("[[1985]] ;"), suggestion("[[2005]] ;")));
  }

  @DisplayName("should extend the error over letters following the link and complete the year")
  @Test
  void extendOverTextAfterLink() {
    // GIVEN
    final String text = "[[2005|200]]5 [[2005|200]]x1 [[2005|200]]4 [[2006|300]],x";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[[2005|200]]5",
                new Replacement("[[2005]]", true),
                suggestion("[[2005]]5"),
                suggestion("[[200]]5")),
            error(text, "[[2005|200]]x1", suggestion("[[2005]]x1"), suggestion("[[200]]x1")),
            error(text, "[[2005|200]]4", suggestion("[[2005]]4"), suggestion("[[200]]4")),
            error(text, "[[2006|300]]", suggestion("[[2006]]"), suggestion("[[300]]")));
  }

  @DisplayName("should suggest each help request, the first one automatic in articles")
  @Test
  void suggestHelpRequests() {
    // GIVEN
    givenLegacyConfiguration(
        Map.of("error_526_ask_help_frwiki", LEGACY_HELP + "\nOther|{{Other}}\nText|plain"));
    final String text = "[[1985|2005,]] b";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[[1985|2005,]]",
                suggestion("[[1985]],"),
                suggestion("[[2005]],"),
                helpRequest("[[1985|2005]]" + HELP_TEMPLATE + ",", HELP_LABEL, true),
                helpRequest("[[1985|2005]]{{Other}},", "Other", false),
                helpRequest("[[1985|2005]]plain,", "Text", false)));
  }

  @DisplayName("should not make the help request automatic when it is not safe")
  @Test
  void helpRequestNotAutomatic() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_526_ask_help_frwiki", LEGACY_HELP));
    final String text =
        "[[1985|2005]]{{Fix}} [[1985 film#a|2005]] [[1985 (a|2005]] [[1985 a)|2005]]"
            + " [[1985|200]]x [[1985|2005]]";
    final String atEnd = "[[1985|2005]]";

    // WHEN
    final List<CheckError> articleErrors = analyze("Paris", text);
    final List<CheckError> otherNamespaceErrors = analyze("Template:Livre", "[[1985|2005]] b");
    final List<CheckError> endErrors = analyze("Paris", atEnd);

    // THEN
    Assertions.assertThat(automaticReplacements(articleErrors)).isEmpty();
    Assertions.assertThat(automaticReplacements(otherNamespaceErrors)).isEmpty();
    Assertions.assertThat(automaticReplacements(endErrors)).isEmpty();
  }

  @DisplayName("should not make a help request automatic when its text is not a template")
  @Test
  void helpRequestWithoutTemplateNotAutomatic() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_526_ask_help_frwiki", "Label|plain"));

    // WHEN
    final List<CheckError> errors = analyze("Paris", "[[1985|2005]] b");

    // THEN
    Assertions.assertThat(automaticReplacements(errors)).isEmpty();
  }

  @DisplayName("should make the help request automatic in an article, from legacy properties")
  @Test
  void helpRequestAutomatic() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_526_ask_help_frwiki", LEGACY_HELP));

    // WHEN
    final List<CheckError> errors = analyze("Paris", "[[1985|2005]] b");

    // THEN
    Assertions.assertThat(automaticReplacements(errors))
        .containsExactly(helpRequest("[[1985|2005]]" + HELP_TEMPLATE, HELP_LABEL, true));
  }

  @DisplayName("should read help requests from YAML, replacing legacy properties")
  @Test
  void readHelpRequestsFromYaml() {
    // GIVEN
    final String yaml =
        """
        ask_help:
          - label: Mark | to fix
            text: "{{Fix|date=1|reason=a}}"
        """;
    givenYamlConfiguration(Map.of("error_526_ask_help_frwiki", "Legacy|{{Legacy}}"), yaml);
    final String text = "[[1985|2005]] b";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "[[1985|2005]]",
                suggestion("[[1985]]"),
                suggestion("[[2005]]"),
                helpRequest("[[1985|2005]]{{Fix|date=1|reason=a}}", "Mark | to fix", true)));
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private void givenLegacyConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private void givenYamlConfiguration(final Map<String, String> properties, final String yaml) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(properties, Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }

  private static List<Replacement> automaticReplacements(final List<CheckError> errors) {
    return errors.stream().flatMap(error -> error.automaticReplacement().stream()).toList();
  }

  private static Replacement suggestion(final String text) {
    return new Replacement(text, false);
  }

  private static Replacement helpRequest(
      final String text, final String label, final boolean automatic) {
    return new Replacement(text, label, automatic);
  }

  private static CheckError error(
      final String text, final String found, final Suggestion... suggestions) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), List.of(suggestions));
  }
}
