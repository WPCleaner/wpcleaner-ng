package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a529;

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
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm529Test {

  private static final int ALGORITHM = 529;
  private static final String ISBN_TEMPLATES = "general_isbn_templates";
  private static final String ISBN_INTERWIKIS = "general_isbn_interwikis";
  private static final String ISBN_IGNORE_TEMPLATES = "isbn_ignore_templates";
  private static final String MAGIC_LINKS_IGNORE_PARAMETERS =
      "general_magic_links_ignore_parameters";
  private static final String AUTOMATIC = "error_529_automatic_frwiki";
  private static final String TEMPLATES = "ISBN|1|true\nLien ISBN|id,1|true";
  private static final String NUMBER = "978-2-07-036822-5";

  @Autowired private CheckAlgorithm529 algorithm;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of());
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report ISBN magic links, with no replacement when nothing is configured")
  @Test
  void reportMagicLinks() {
    // WHEN
    final List<CheckError> errors = analyze("A ISBN 2070368225 b ISBN&nbsp;" + NUMBER + " c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 17, List.of()),
            new CheckError(ALGORITHM, 20, 47, List.of()));
  }

  @DisplayName("should not report PMID, RFC, ISBN without a space or with a wrong length")
  @Test
  void ignoreOtherTexts() {
    // WHEN
    final List<CheckError> errors =
        analyze(
            "PMID 12345 a RFC 123 b ISBN2070368225 c ISBN: 2070368225 d ISBN 207036822 e xISBN 2070368225");

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName(
      "should not report ISBN in links, comments, nowiki or the value of an ISBN parameter")
  @Test
  void ignoreOtherElements() {
    // GIVEN
    givenConfiguration(Map.of(ISBN_TEMPLATES, "Lien ISBN|id|true"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "[[ISBN 2070368225]] [http://a.org ISBN 2070368225] <!-- ISBN 2070368225 -->"
                + " <nowiki>ISBN 2070368225</nowiki> {{Livre|isbn=ISBN 2070368225}}"
                + " {{Livre|isbn2=ISBN 2070368225}} {{Lien ISBN|id=ISBN 2070368225}}"
                + " {{Autre|texte=ISBN 2070368225}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(219);
  }

  @DisplayName(
      "should report the parameters of the templates to ignore and ignore those of the default ISBN template")
  @Test
  void reportParameterOfIgnoredTemplate() {
    // GIVEN
    givenConfiguration(Map.of(ISBN_IGNORE_TEMPLATES, "Livre"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "{{Livre|isbn=ISBN 2070368225}} {{ISBN|ISBN 2070368225}} {{Autre|isbn=ISBN 2070368225}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(13);
  }

  @DisplayName("should not report ISBN in the configured parameters of a template")
  @Test
  void ignoreConfiguredParameters() {
    // GIVEN
    givenConfiguration(Map.of(MAGIC_LINKS_IGNORE_PARAMETERS, "Ouvrage|id\nNowiki|1"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "{{Ouvrage|id=ISBN 2070368225|titre=ISBN 2070368225}} {{nowiki|ISBN 2070368225}}"
                + " {{Autre|id=ISBN 2070368225}}");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(35, 91);
  }

  @DisplayName("should suggest the ISBN templates marked as suggested, then the interwikis")
  @Test
  void suggestTemplatesThenInterwikis() {
    // GIVEN
    givenConfiguration(
        Map.of(
            ISBN_TEMPLATES,
            TEMPLATES + "\nLivre|isbn|false",
            ISBN_INTERWIKIS,
            "wikidata|Wikidata\n|x"));

    // WHEN
    final List<CheckError> errors = analyze("A ISBN 2070368225 b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                17,
                List.of(
                    suggestion("{{ISBN|2070368225}}"),
                    suggestion("{{Lien ISBN|id=2070368225}}"),
                    suggestion("[[:wikidata:2070368225|ISBN 2070368225]]"))));
  }

  @DisplayName(
      "should include the parentheses and small tags around the ISBN, and offer to keep them")
  @Test
  void extendToSurroundingCharacters() {
    // GIVEN
    givenConfiguration(Map.of(ISBN_TEMPLATES, "ISBN|1|true", ISBN_INTERWIKIS, "d"));
    final String text = "a <small>(ISBN 2070368225)</small> b (ISBN 2070368225";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                2,
                34,
                List.of(
                    suggestion("{{ISBN|2070368225}}"),
                    suggestion("<small>({{ISBN|2070368225}})</small>"),
                    suggestion("[[:d:2070368225|ISBN 2070368225]]"),
                    suggestion("<small>([[:d:2070368225|ISBN 2070368225]])</small>"))),
            new CheckError(
                ALGORITHM,
                37,
                53,
                List.of(
                    suggestion("{{ISBN|2070368225}}"),
                    suggestion("({{ISBN|2070368225}}"),
                    suggestion("[[:d:2070368225|ISBN 2070368225]]"),
                    suggestion("([[:d:2070368225|ISBN 2070368225]]"))));
  }

  @DisplayName("should replace automatically an ISBN surrounded by the prefix and suffix of a line")
  @Test
  void replaceAutomaticallyWithPrefixAndSuffix() {
    // GIVEN
    givenConfiguration(Map.of(ISBN_TEMPLATES, TEMPLATES));
    givenLegacyConfiguration(Map.of(AUTOMATIC, "ISBN|<small>(|)</small>\nISBN|(|)"));

    // WHEN
    final List<CheckError> errors =
        analyze("a <small>(  ISBN 2070368225 )</small> b (ISBN 2070368225) c");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 37, List.of(automatic("{{ISBN|2070368225}}"))),
            new CheckError(ALGORITHM, 40, 57, List.of(automatic("{{ISBN|2070368225}}"))));
  }

  @DisplayName("should keep the order of the lines to choose the automatic replacement")
  @Test
  void chooseFirstMatchingLine() {
    // GIVEN
    givenConfiguration(Map.of(ISBN_TEMPLATES, TEMPLATES));
    givenLegacyConfiguration(Map.of(AUTOMATIC, "Lien ISBN|(|)\nISBN|(|)"));

    // WHEN
    final List<CheckError> errors = analyze("(ISBN 2070368225)");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 0, 17, List.of(automatic("{{Lien ISBN|id=2070368225}}"))));
  }

  @DisplayName(
      "should require a space, a line start or a separator when prefix and suffix are empty")
  @Test
  void replaceAutomaticallyWithoutPrefixAndSuffix() {
    // GIVEN
    givenConfiguration(Map.of(ISBN_TEMPLATES, TEMPLATES));
    givenLegacyConfiguration(Map.of(AUTOMATIC, "ISBN||"));

    // WHEN
    final List<CheckError> errors =
        analyze(
            "ISBN 2070368225, a ISBN 2070368225 b\nISBN 2070368225\n-ISBN 2070368225 (ISBN 2070368225) ISBN 2070368225<br>");

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst().automatic())
        .containsExactly(true, true, true, false, false, true);
  }

  @DisplayName("should not replace automatically when the prefix or suffix is missing")
  @Test
  void keepSuggestionsWhenNoAutomaticMatch() {
    // GIVEN
    givenConfiguration(Map.of(ISBN_TEMPLATES, "ISBN|1|true"));
    givenLegacyConfiguration(Map.of(AUTOMATIC, "ISBN|(|)"));

    // WHEN
    final List<CheckError> errors = analyze("ISBN 2070368225 ISBN 2070368225)");

    // THEN
    Assertions.assertThat(errors).extracting(CheckError::begin).containsExactly(0, 16);
    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::automatic)
        .containsOnly(false);
  }

  @DisplayName("should not replace automatically with a template that is not suggested")
  @Test
  void ignoreAutomaticLinesOfUnknownTemplates() {
    // GIVEN
    givenConfiguration(Map.of(ISBN_TEMPLATES, "ISBN|1|true\nLivre|isbn|false"));
    givenLegacyConfiguration(Map.of(AUTOMATIC, "Livre||\nOther||\n|<|>"));

    // WHEN
    final List<CheckError> errors = analyze("a ISBN 2070368225 b");

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(ALGORITHM, 2, 17, List.of(suggestion("{{ISBN|2070368225}}"))));
  }

  @DisplayName("should read the automatic replacements from YAML, replacing the legacy ones")
  @Test
  void readAutomaticReplacementsFromYaml() {
    // GIVEN
    givenConfiguration(Map.of(ISBN_TEMPLATES, TEMPLATES));
    final String yaml =
        """
        automatic:
          - template: Lien ISBN
            prefix: "["
            suffix: "]"
          - template: ISBN
        """;
    givenYamlConfiguration(Map.of(AUTOMATIC, "ISBN|(|)"), yaml);

    // WHEN
    final List<CheckError> errors = analyze("[ISBN 2070368225] (ISBN 2070368225) ISBN 2070368225");

    // THEN
    Assertions.assertThat(errors)
        .extracting(error -> error.replacements().getFirst())
        .containsExactly(
            automatic("{{Lien ISBN|id=2070368225}}"),
            suggestion("{{ISBN|2070368225}}"),
            automatic("{{ISBN|2070368225}}"));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private void givenConfiguration(final Map<String, String> generalProperties) {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(generalProperties, Map.of()));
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

  private static Replacement suggestion(final String text) {
    return new Replacement(text, false);
  }

  private static Replacement automatic(final String text) {
    return new Replacement(text, true);
  }
}
