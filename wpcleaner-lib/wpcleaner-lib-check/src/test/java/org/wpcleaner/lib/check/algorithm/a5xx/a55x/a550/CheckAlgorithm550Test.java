package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a550;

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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm550Test {

  private static final int ALGORITHM = 550;
  private static final String LEGACY_LINKS =
      """
      Espace typographique
      Bracket#Parentheses""";

  @Autowired private CheckAlgorithm550 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(legacyConfiguration());
  }

  @DisplayName("should suggest removing a link without text")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[Paris|<nowiki/>]]",
        "[[Paris|<nowiki></nowiki>]]",
        "[[Paris|<NoWiki />]]",
        "[[Paris|'']]",
        "[[Paris|''''']]",
        "[[Paris|''<nowiki/>'']]",
        "[[#Section|<nowiki/>]]"
      })
  void reportLinkWithoutSpace(final String link) {
    Assertions.assertThat(analyze(link))
        .containsExactly(error(0, link.length(), new Replacement("", false)));
  }

  @DisplayName("should also suggest a space when the text of the link has one")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[Paris| ]]",
        "[[Paris|   ]]",
        "[[Paris|\u00A0]]",
        "[[Paris|&nbsp;]]",
        "[[Paris|''&nbsp;'']]",
        "[[Paris|<nowiki> </nowiki>]]",
        "[[#Section| ]]"
      })
  void reportLinkWithSpace(final String link) {
    Assertions.assertThat(analyze("a" + link + "b"))
        .containsExactly(
            error(1, 1 + link.length(), new Replacement("", false), new Replacement(" ", false)));
  }

  @DisplayName("should not suggest a space next to another one")
  @ParameterizedTest
  @ValueSource(strings = {"a [[Paris| ]]b", "a[[Paris| ]] b", "a\u00A0[[Paris| ]]b"})
  void noSpaceNextToSpace(final String text) {
    final int begin = text.indexOf('[');

    Assertions.assertThat(analyze(text))
        .containsExactly(error(begin, begin + 11, new Replacement("", false)));
  }

  @CsvSource({
    "«[[Paris| ]]a, 1",
    "—[[Paris|&nbsp;]]a, 1",
    "a[[Paris|''&nbsp;'']]», 1",
    "a[[Paris| ]]:, 1",
    "a[[Paris| ]];, 1",
    "a[[Paris| ]]%, 1",
    "a[[Paris| ]]—, 1"
  })
  @DisplayName("should fix a typographic space next to some punctuation")
  @ParameterizedTest
  void typographicSpace(final String text, final int begin) {
    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                begin,
                text.lastIndexOf(']') + 1,
                new Replacement(" ", true),
                new Replacement("", false)));
  }

  @DisplayName("should not fix other texts or other punctuation automatically")
  @ParameterizedTest
  @ValueSource(strings = {"«[[Paris|  ]]a", "»[[Paris| ]]a", "a[[Paris| ]]«"})
  void noTypographicSpace(final String text) {
    Assertions.assertThat(analyze(text))
        .flatExtracting(CheckError::replacements)
        .containsExactly(new Replacement("", false), new Replacement(" ", false));
  }

  @CsvSource(
      delimiter = '>',
      textBlock =
          """
          "a''[[Paris|<nowiki/>]]''b"       > 1 > 24
          "a'''[[Paris|<nowiki/>]]'''b"     > 1 > 26
          "a'''''[[Paris|<nowiki/>]]'''''b" > 1 > 30
          "a''''[[Paris|<nowiki/>]]''''b"   > 5 > 24
          "a'''[[Paris|<nowiki/>]]''b"      > 4 > 23
          "a'[[Paris|<nowiki/>]]'b"         > 2 > 21
          """,
      quoteCharacter = '"')
  @DisplayName("should include the formatting around the link")
  @ParameterizedTest
  void formattingAround(final String text, final int begin, final int end) {
    Assertions.assertThat(analyze(text))
        .containsExactly(error(begin, end, new Replacement("", false)));
  }

  @DisplayName("should only fix automatically in the main namespace")
  @Test
  void otherNamespace() {
    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("User:Test", "«[[Paris| ]]a"));

    Assertions.assertThat(errors)
        .containsExactly(error(1, 12, new Replacement(" ", false), new Replacement("", false)));
  }

  @DisplayName("should not report other links")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[Paris]]",
        "[[Paris|]]",
        "[[Paris|city]]",
        "[[Paris| city ]]",
        "[[Paris|'''']]",
        "[[Paris|''''''']]",
        "[[Paris|'']']]",
        "[[Paris|']]",
        "[[Paris|&#32;]]",
        "[[Paris|<br/>]]",
        "[[Paris|<nowiki>a</nowiki>]]",
        "[[Paris|<!-- a -->]]",
        "[[Paris|\n]]",
        "[[Category:Paris| ]]",
        "[[File:Paris.png| ]]",
        "[[fr:Paris| ]]",
        "[[wikt:Paris| ]]",
        "<nowiki>[[Paris| ]]</nowiki>",
        "<!-- [[Paris| ]] -->",
        "<pre>[[Paris| ]]</pre>",
        "{{#tag:timeline|\nat:1 text:[[Paris| ]]\n}}",
        "<timeline>\nat:1 text:[[Paris| ]]\n</timeline>"
      })
  void ignoreOtherLinks(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should report links inside other elements")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[File:Paris.png|thumb|[[Paris| ]]]]",
        "<ref>[[Paris| ]]</ref>",
        "{{Template|[[Paris| ]]}}",
        "{{#tag:ref|[[Paris| ]]}}",
        "{{#tag:timeline|a}}[[Paris| ]]"
      })
  void reportNestedLinks(final String text) {
    Assertions.assertThat(analyze(text)).hasSize(1);
  }

  @DisplayName("should ignore the configured links")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[Espace typographique|&nbsp;]]",
        "[[espace_typographique#Use| ]]",
        "[[Bracket#Parentheses| ]]"
      })
  void ignoreConfiguredLinks(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should report another section of a link configured with a section")
  @ParameterizedTest
  @ValueSource(strings = {"[[Bracket| ]]", "[[Bracket#Square| ]]"})
  void reportOtherSections(final String text) {
    Assertions.assertThat(analyze(text)).hasSize(1);
  }

  @DisplayName("should read the links from the YAML configuration instead of the legacy one")
  @Test
  void readYamlConfiguration() {
    givenConfiguration(
        legacyConfiguration()
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse(
                        """
                        ignore_links:
                          - Paris
                        """))));

    Assertions.assertThat(analyze("[[Paris| ]]")).isEmpty();
    Assertions.assertThat(analyze("[[Espace typographique| ]]")).hasSize(1);
  }

  private static CheckError error(
      final int begin, final int end, final Replacement... replacements) {
    return new CheckError(ALGORITHM, begin, end, List.of(replacements));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }

  private void givenConfiguration(final CheckWikiConfiguration configuration) {
    checkWikiRepository.setConfiguration(PageAnalysisTestFactory.WIKI, configuration);
  }

  private static CheckWikiConfiguration legacyConfiguration() {
    return CheckWikiConfiguration.of(
        Map.of("error_550_ignore_links_enwiki", LEGACY_LINKS), Map.of(), "enwiki");
  }
}
