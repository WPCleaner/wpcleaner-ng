package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a548;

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
class CheckAlgorithm548Test {

  private static final int ALGORITHM = 548;
  private static final String LEGACY_LINKS =
      """
      comma
      Bracket#Parentheses
      API .""";

  @Autowired private CheckAlgorithm548 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(legacyConfiguration());
  }

  @CsvSource(
      delimiter = '>',
      textBlock =
          """
          '[[Paris|city,]]' > '[[Paris|city]],' > true
          '[[Paris|city;]]' > '[[Paris|city]];' > true
          '[[Paris|city (]]' > '[[Paris|city]] (' > true
          '[[Paris|city, ]]' > '[[Paris|city]], ' > true
          '[http://a.com city,]' > '[http://a.com city],' > true
          '[[wikt:Paris|city,]]' > '[[wikt:Paris|city]],' > true
          '[[Paris,|city,]]' > '[[Paris,|city]],' > false
          """)
  @DisplayName("should suggest moving the punctuation after the link")
  @ParameterizedTest
  void movePunctuation(final String link, final String replacement, final boolean automatic) {
    Assertions.assertThat(analyze(link))
        .containsExactly(
            new CheckError(
                ALGORITHM, 0, link.length(), List.of(new Replacement(replacement, automatic))));
  }

  @CsvSource(
      delimiter = '>',
      textBlock =
          """
          '[[Paris|city,]]' > '[[Paris|city]],' > false
          '[[wikt:Paris|city,]]' > '[[wikt:Paris|city]],' > false
          '[http://a.com city,]' > '[http://a.com city],' > true
          """)
  @DisplayName("should not move the punctuation automatically before a link trail")
  @ParameterizedTest
  void movePunctuationBeforeLetters(
      final String link, final String replacement, final boolean automatic) {
    Assertions.assertThat(analyze(link + "s"))
        .containsExactly(
            new CheckError(
                ALGORITHM, 0, link.length(), List.of(new Replacement(replacement, automatic))));
  }

  @CsvSource(
      delimiter = '>',
      textBlock =
          """
          '[[Paris|,]]' > ',' > true
          '[[Paris|.]]' > '.' > true
          '[[Paris|:]]' > ':' > true
          '[[Paris|)]]' > ')' > true
          '[[Paris|;]]' > ';' > true
          '[[Paris|(]]' > '(' > true
          '[[Paris|, ]]' > ', ' > false
          '[[Paris| ,]]' > ' ,' > false
          '[[Paris.|.]]' > '.' > false
          '[http://a.com .]' > '.' > false
          '[[wikt:Paris|,]]' > ',' > false
          """)
  @DisplayName("should suggest removing a link whose text is only punctuation")
  @ParameterizedTest
  void removeLink(final String link, final String replacement, final boolean automatic) {
    Assertions.assertThat(analyze("a " + link))
        .containsExactly(
            new CheckError(
                ALGORITHM, 2, 2 + link.length(), List.of(new Replacement(replacement, automatic))));
  }

  @DisplayName("should not report other links")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[Paris]]",
        "[[Paris,]]",
        "[[Paris|]]",
        "[[Paris| ]]",
        "[[Paris|city.]]",
        "[[Paris|city:]]",
        "[[Paris|(city)]]",
        "[[Paris|city&nbsp;]]",
        "[[Paris|city&#32;]]",
        "[[Paris|city, town]]",
        "[[Paris|a&b;]]",
        "[http://a.com]",
        "http://a.com/,",
        "[[Category:Paris|,]]",
        "[[File:Paris.png|thumb|city,]]",
        "[[fr:Paris|,]]",
        "<nowiki>[[Paris|,]]</nowiki>",
        "<!-- [[Paris|,]] -->",
        "<pre>[[Paris|,]]</pre>",
        "<timeline>\nat:1 text:[[Paris|city,]]\n</timeline>"
      })
  void ignoreOtherLinks(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should report links inside other elements")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[File:Paris.png|thumb|[[Paris|city,]]]]",
        "<ref>[http://a.com city,]</ref>",
        "{{Template|[[Paris|city,]]}}"
      })
  void reportNestedLinks(final String text) {
    Assertions.assertThat(analyze(text)).hasSize(1);
  }

  @DisplayName("should only report pages of the main namespace")
  @Test
  void ignoreOtherNamespaces() {
    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("User:Test", "[[Paris|,]]"));

    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should ignore the configured links")
  @ParameterizedTest
  @ValueSource(
      strings = {"[[Comma|,]]", "[[comma#Use|,]]", "[[Bracket#Parentheses|(]]", "[[API .|.]]"})
  void ignoreConfiguredLinks(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should report another section of a link configured with a section")
  @ParameterizedTest
  @ValueSource(strings = {"[[Bracket|(]]", "[[Bracket#Square|(]]"})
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
                          - Semicolon
                        """))));

    Assertions.assertThat(analyze("[[Semicolon|;]]")).isEmpty();
    Assertions.assertThat(analyze("[[Comma|,]]")).hasSize(1);
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Test", text));
  }

  private void givenConfiguration(final CheckWikiConfiguration configuration) {
    checkWikiRepository.setConfiguration(PageAnalysisTestFactory.WIKI, configuration);
  }

  private static CheckWikiConfiguration legacyConfiguration() {
    return CheckWikiConfiguration.of(
        Map.of("error_548_ignore_links_enwiki", LEGACY_LINKS), Map.of(), "enwiki");
  }
}
