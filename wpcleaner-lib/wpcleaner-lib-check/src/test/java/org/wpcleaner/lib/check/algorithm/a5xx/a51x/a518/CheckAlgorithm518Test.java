package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a518;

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
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm518Test {

  private static final int ALGORITHM = 518;

  @Autowired private CheckAlgorithm518 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should offer to keep the content of a complete tag")
  @Test
  void keepContent() {
    final String tag = "<nowiki>abc</nowiki>";
    final String text = "Texte " + tag + " suite";

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors).containsExactly(error(text, tag, replacement("abc")));
  }

  @DisplayName("should not report other namespaces")
  @Test
  void ignoreOtherNamespaces() {
    final String text = "Texte <nowiki>abc</nowiki> suite";

    Assertions.assertThat(analyze("Utilisateur:Test", text)).isEmpty();
    Assertions.assertThat(analyze("Modèle:Test", text)).isEmpty();
  }

  @DisplayName("should not report nowiki tags in comments or inside another nowiki")
  @Test
  void ignoreExcludedAreas() {
    final String text = "A <!-- <nowiki>x</nowiki> --> B <pre><nowiki>y</nowiki></pre> C";

    Assertions.assertThat(analyze("Paris", text)).isEmpty();
  }

  @DisplayName("should report each tag of the page")
  @Test
  void reportEachTag() {
    final String first = "<nowiki>a</nowiki>";
    final String second = "<NOWIKI>b</NOWIKI>";
    final String text = first + " et " + second;

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors)
        .containsExactly(
            error(text, first, replacement("a")), error(text, second, replacement("b")));
  }

  @DisplayName("should offer to remove a tag without its closing tag or opening tag")
  @Test
  void removePartialTags() {
    final String complete = "<nowiki> B </nowiki>";
    final String unopened = "</nowiki>";
    final String unclosed = "<nowiki>";
    final String text = "A " + complete + " C " + unopened + " D " + unclosed + " E";

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors)
        .containsExactly(
            error(text, complete, replacement(" B ")),
            errorAt(text.indexOf(unopened, complete.length() + 2), unopened, replacement("")),
            errorAt(text.lastIndexOf(unclosed), unclosed, replacement("")));
  }

  @DisplayName("should offer to replace or remove a self closing tag")
  @Test
  void selfClosingTag() {
    final String tag = "<nowiki/>";
    final String text = "a" + tag + "b";

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors)
        .containsExactly(error(text, tag, replacement(" "), replacement("")));
  }

  @DisplayName("should offer to remove a link containing only a self closing tag")
  @Test
  void linkWithOnlyASelfClosingTag() {
    final String link = "[[Lyon|<nowiki/> ]]";
    final String text = "Texte " + link + " suite";

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors).containsExactly(error(text, link, replacement("")));
  }

  @DisplayName("should not remove a link whose text has more than the self closing tag")
  @Test
  void linkWithMoreThanASelfClosingTag() {
    final String tag = "<nowiki/>";
    final String text = "Texte [[Lyon|la <nowiki/>ville]] suite";

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors)
        .containsExactly(error(text, tag, replacement(" "), replacement("")));
  }

  @DisplayName("should escape a content made of a single tag")
  @Test
  void escapeSingleTag() {
    final String tag = "<nowiki><br></nowiki>";
    final String text = "Texte " + tag;

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors)
        .containsExactly(error(text, tag, replacement("&lt;br&gt;"), replacement("<br>")));
  }

  @DisplayName("should not escape a content with several tags")
  @Test
  void doNotEscapeSeveralTags() {
    final String closingFirst = "<nowiki><a>b</nowiki>";
    final String openingFirst = "<nowiki><a<b></nowiki>";
    final String text = closingFirst + " " + openingFirst;

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors)
        .containsExactly(
            error(text, closingFirst, replacement("<a>b")),
            error(text, openingFirst, replacement("<a<b>")));
  }

  @DisplayName("should remove leading spaces only when the tag starts a line")
  @Test
  void removeLeadingSpacesAtLineStart() {
    final String tag = "<nowiki>  a </nowiki>";
    final String atLineStart = "Texte\n" + tag;
    final String inLine = "Texte " + tag;

    Assertions.assertThat(analyze("Paris", tag))
        .containsExactly(error(tag, tag, replacement("a ")));
    Assertions.assertThat(analyze("Paris", atLineStart))
        .containsExactly(error(atLineStart, tag, replacement("a ")));
    Assertions.assertThat(analyze("Paris", inLine))
        .containsExactly(error(inLine, tag, replacement("  a ")));
  }

  @DisplayName("should offer templates replacing the special characters from the legacy properties")
  @Test
  void legacyTemplates() {
    givenLegacyConfiguration(
        Map.of(
            "error_518_apostrophe_template_frwiki", "'",
            "error_518_asterisk_template_frwiki", "*",
            "error_518_open_sb_template_frwiki", "!(",
            "error_518_close_sb_template_frwiki", ")!"));
    final String tag = "<nowiki>l'a*[b]</nowiki>";
    final String text = "Texte " + tag;

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors)
        .containsExactly(
            error(text, tag, replacement("l{{'}}a{{*}}{{!(}}b{{)!}}"), replacement("l'a*[b]")));
  }

  @DisplayName("should offer only the templates that are configured")
  @Test
  void partialTemplates() {
    givenLegacyConfiguration(Map.of("error_518_asterisk_template_frwiki", "asterisk"));
    final String tag = "<nowiki>l'a*</nowiki>";
    final String text = "Texte " + tag;

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors)
        .containsExactly(error(text, tag, replacement("l'a{{asterisk}}"), replacement("l'a*")));
  }

  @DisplayName("should not offer a template when the character is absent or the name is empty")
  @Test
  void noTemplateWithoutCharacters() {
    givenLegacyConfiguration(Map.of("error_518_apostrophe_template_frwiki", " "));
    final String tag = "<nowiki>l'a</nowiki>";
    final String text = "Texte " + tag;

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors).containsExactly(error(text, tag, replacement("l'a")));
  }

  @DisplayName("should read templates from YAML instead of the legacy configuration")
  @Test
  void readYamlParameters() {
    final String yaml =
        """
        apostrophe_template:
          - Apos
        """;
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(
                    "error_518_apostrophe_template_frwiki", "Legacy",
                    "error_518_asterisk_template_frwiki", "asterisk"),
                Map.of(),
                "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
    final String tag = "<nowiki>l'a*</nowiki>";
    final String text = "Texte " + tag;

    final List<CheckError> errors = analyze("Paris", text);

    Assertions.assertThat(errors)
        .containsExactly(error(text, tag, replacement("l{{Apos}}a*"), replacement("l'a*")));
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private void givenLegacyConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private static Replacement replacement(final String text) {
    return new Replacement(text, false);
  }

  private static CheckError errorAt(
      final int begin, final String found, final Replacement... replacements) {
    return new CheckError(ALGORITHM, begin, begin + found.length(), List.of(replacements));
  }

  private static CheckError error(
      final String text, final String found, final Replacement... replacements) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), List.of(replacements));
  }
}
