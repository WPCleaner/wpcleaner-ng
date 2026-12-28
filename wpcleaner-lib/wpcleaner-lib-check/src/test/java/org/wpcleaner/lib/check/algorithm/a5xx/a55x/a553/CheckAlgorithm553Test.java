package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a553;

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
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm553Test {

  private static final int ALGORITHM = 553;

  @Autowired private CheckAlgorithm553 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report a self closing or empty nowiki tag after an internal link")
  @ParameterizedTest
  @ValueSource(
      strings = {"[[a]]<nowiki/>", "[[a]]<nowiki />", "[[a]]<NOWIKI/>", "[[a]]<nowiki></nowiki>"})
  void detectEmptyNowiki(final String error) {
    // GIVEN
    final String text = "Text " + error + " end";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM, 5, 5 + error.length(), List.of(new Replacement("[[a]]", true))));
  }

  @DisplayName("should not report other nowiki tags")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "[[a]] <nowiki/>s",
        "[[a]]s<nowiki/>",
        "a]]<nowiki/>s",
        "[http://a.org b]<nowiki/>s",
        "[[File:a.jpg]]<nowiki/>s",
        "[[Category:a]]<nowiki/>s",
        "[[a]]<nowiki>s</nowiki>",
        "[[a]]<nowiki> </nowiki>",
        "<!-- [[a]]<nowiki/>s -->",
        "<nowiki>[[a]]<nowiki/>s</nowiki>",
        "[[a]]<br/>s"
      })
  void ignoreOtherTags(final String text) {
    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @CsvSource(
      delimiter = ';',
      value = {
        "''; true",
        "' a'; true",
        "', a'; true",
        "') a'; true",
        "'<br>'; true",
        "1; false",
        "{{a}}; false",
        "[[b]]; false"
      })
  @DisplayName("should remove the tag automatically only when the following text is safe")
  @ParameterizedTest
  void removeTag(final String following, final boolean automatic) {
    // WHEN
    final List<CheckError> errors = analyze("[[a]]<nowiki/>" + following);

    // THEN
    Assertions.assertThat(errors.getFirst().replacements())
        .containsExactly(new Replacement("[[a]]", automatic));
  }

  @DisplayName("should suggest what to do with a suffix after a link without text")
  @Test
  void suffixAfterLinkWithoutText() {
    // WHEN
    final List<CheckError> errors = analyze("[[dog]]<nowiki/>s here");

    // THEN
    Assertions.assertThat(errors)
        .singleElement()
        .satisfies(
            error -> {
              Assertions.assertThat(error.begin()).isZero();
              Assertions.assertThat(error.end()).isEqualTo(17);
              Assertions.assertThat(error.replacements())
                  .containsExactly(
                      new Replacement("[[dog]]s", false),
                      new Replacement("[[dogs]]", false),
                      new Replacement("[[dog]]", false),
                      new Replacement("[[dog]] s", false));
              Assertions.assertThat(error.suggestions())
                  .filteredOn(ExternalView.class::isInstance)
                  .extracting(view -> ((ExternalView) view).label())
                  .containsExactly("External Viewer - dog", "External Viewer - dogs");
            });
  }

  @DisplayName("should automatically keep a configured suffix in the link")
  @Test
  void acceptedSuffix() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_553_suffixes_testwiki", "s"));

    // WHEN
    final List<CheckError> errors = analyze("[[dog|hound]]<nowiki/>s");

    // THEN
    Assertions.assertThat(errors.getFirst().replacements())
        .containsExactly(
            new Replacement("[[dog|hounds]]", true),
            new Replacement("hounds", false),
            new Replacement("[[dog|hound]] s", false));
  }

  @DisplayName("should automatically remove the tag for a configured suffix")
  @Test
  void acceptedSuffixWithoutText() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_553_suffixes_testwiki", "s"));

    // WHEN
    final List<CheckError> errors = analyze("[[dog]]<nowiki/>s");

    // THEN
    Assertions.assertThat(errors.getFirst().automaticReplacement())
        .contains(new Replacement("[[dog]]s", true));
  }

  @DisplayName("should offer only one automatic replacement")
  @Test
  void singleAutomaticReplacement() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_553_suffixes_testwiki", "s"));

    // WHEN
    final List<CheckError> errors = analyze("[[a|dog,]]<nowiki/>s");

    // THEN
    Assertions.assertThat(errors.getFirst().replacements())
        .contains(new Replacement("[[a|dog]],s", false))
        .filteredOn(Replacement::automatic)
        .containsExactly(new Replacement("[[a|dog,s]]", true));
  }

  @CsvSource(
      delimiter = ';',
      value = {
        "[[Dogs|dog]]; [[dogs]]",
        "[[Élans|elan]]; [[Élans|elans]]",
        "[[Dogs (animal)|dog]]; [[Dogs (animal)|dogs]]",
        "[[Dogs, the animals|dog]]; [[Dogs, the animals|dogs]]",
        "[[Big-hounds|big hound]]; [[Big-hounds|big hounds]]",
        "[[x#Dogs|x#Dog]]; [[x#Dogs]]",
        "[[a#Dogs|dog]]; [[a#Dogs|dogs]]"
      })
  @DisplayName("should automatically keep a suffix when the new text matches the target")
  @ParameterizedTest
  void naturalText(final String link, final String expected) {
    // GIVEN
    final String text = link + "<nowiki/>s";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    final Replacement first = errors.getFirst().replacements().getFirst();
    Assertions.assertThat(first.text()).isEqualTo(expected);
    Assertions.assertThat(first.automatic()).isEqualTo(!link.startsWith("[[a#"));
  }

  @DisplayName("should not match a short text inside the target")
  @Test
  void shortTextInsideTarget() {
    // WHEN
    final List<CheckError> errors = analyze("[[Big cats|cat]]<nowiki/>s");

    // THEN
    Assertions.assertThat(errors.getFirst().automaticReplacement()).isEmpty();
  }

  @DisplayName("should suggest moving a trailing single letter out of the link")
  @Test
  void trailingLetter() {
    // WHEN
    final List<CheckError> errors = analyze("[[Paris|Paris d]]<nowiki/>ans");

    // THEN
    Assertions.assertThat(errors.getFirst().replacements())
        .contains(new Replacement("[[Paris]] dans", true));
  }

  @DisplayName("should move a space from the end of the link before the suffix")
  @Test
  void trailingSpace() {
    // WHEN
    final List<CheckError> errors = analyze("[[a|dog ]]<nowiki/>and");

    // THEN
    Assertions.assertThat(errors.getFirst().replacements())
        .contains(new Replacement("[[a|dog]] and", true))
        .filteredOn(Replacement::automatic)
        .hasSize(1);
  }

  @DisplayName("should move punctuation from the end of the link before the suffix")
  @Test
  void trailingPunctuation() {
    // WHEN
    final List<CheckError> errors = analyze("[[a|dog,]]<nowiki/>and");

    // THEN
    Assertions.assertThat(errors.getFirst().replacements())
        .contains(new Replacement("[[a|dog]],and", true));
  }

  @CsvSource(
      delimiter = ';',
      value = {
        "[[a|dog]]; ' x'; true",
        "[[a|dog]]; ''; true",
        "[[a (b)]]; ' x'; true",
        "[[a|dog]]; ', x'; false",
        "[[a|12]]; ' x'; false"
      })
  @DisplayName("should automatically separate a configured word from the link")
  @ParameterizedTest
  void separatedWord(final String link, final String following, final boolean automatic) {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_553_words_testwiki", "and"));

    // WHEN
    final List<CheckError> errors = analyze(link + "<nowiki/>and" + following);

    // THEN
    Assertions.assertThat(errors.getFirst().replacements())
        .contains(new Replacement(link + " and", automatic));
  }

  @DisplayName("should not offer automatic fixes outside the main namespace")
  @Test
  void noAutomaticOutsideMainNamespace() {
    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(
            PageAnalysisTestFactory.createPageAnalysis("User:Page", "[[a]]<nowiki/>"));

    // THEN
    Assertions.assertThat(errors.getFirst().replacements())
        .containsExactly(new Replacement("[[a]]", false));
  }

  @DisplayName("should read the parameters from the YAML configuration instead of the legacy one")
  @Test
  void yamlParameters() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        legacyConfiguration(Map.of("error_553_suffixes_testwiki", "s"))
            .withParameters(
                Map.of(
                    ALGORITHM,
                    CheckAlgorithmParameters.parse("suffixes:\n  - es\nwords:\n  - and\n"))));

    // WHEN
    final List<CheckError> legacySuffix = analyze("[[a|dog]]<nowiki/>s");
    final List<CheckError> yamlSuffix = analyze("[[a|dog]]<nowiki/>es");
    final List<CheckError> yamlWord = analyze("[[a|dog]]<nowiki/>and");

    // THEN
    Assertions.assertThat(legacySuffix.getFirst().automaticReplacement()).isEmpty();
    Assertions.assertThat(yamlSuffix.getFirst().automaticReplacement())
        .contains(new Replacement("[[a|doges]]", true));
    Assertions.assertThat(yamlWord.getFirst().automaticReplacement())
        .contains(new Replacement("[[a|dog]] and", true));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Page", text));
  }

  private void givenLegacyConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, legacyConfiguration(properties));
  }

  private static CheckWikiConfiguration legacyConfiguration(final Map<String, String> properties) {
    return CheckWikiConfiguration.of(properties, Map.of(), "testwiki");
  }
}
