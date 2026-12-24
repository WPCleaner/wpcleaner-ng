package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a541;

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
class CheckAlgorithm541Test {

  private static final int ALGORITHM = 541;

  @Autowired private CheckAlgorithm541 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void resetConfiguration() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report each obsolete tag")
  @ParameterizedTest
  @ValueSource(strings = {"center", "font", "strike", "tt", "CENTER"})
  void obsoleteTags(final String tag) {
    // WHEN
    final List<CheckError> errors = analyze("a <" + tag + ">b</" + tag + "> c");

    // THEN
    Assertions.assertThat(errors)
        .extracting(CheckError::begin, CheckError::end)
        .containsExactly(Assertions.tuple(2, 8 + 2 * tag.length()));
  }

  @DisplayName("should not report other tags, comments or nowiki")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<big>a</big> <s>b</s> <del>c</del> <code>d</code>",
        "<!-- <center>a</center> -->",
        "<nowiki><font color=red>a</font></nowiki>"
      })
  void notDetected(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should report unpaired and self closing tags without any suggestion")
  @Test
  void unpairedTags() {
    Assertions.assertThat(analyze("a <center> b </font> c <tt/> <big> <tt></tt>"))
        .extracting(CheckError::begin)
        .containsExactly(2, 13, 23, 35);
    Assertions.assertThat(analyze("a <center> b </font> c <tt/>"))
        .containsExactly(error(2, 10), error(13, 20), error(23, 28));
  }

  @DisplayName("should report nested obsolete tags, sorted")
  @Test
  void nestedTags() {
    Assertions.assertThat(analyze("<tt><strike>a</strike></tt>"))
        .extracting(CheckError::begin, CheckError::end)
        .containsExactly(Assertions.tuple(0, 27), Assertions.tuple(4, 22));
  }

  @DisplayName("should convert font attributes to a span style")
  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "color=red| color: red;",
        "color=\"#F00\"| color: #F00;",
        "color=\"#ff0000\"| color: #ff0000;",
        "color=ff0000| color: #ff0000;",
        "COLOR=\" blue \"| color: blue;",
        "face=Arial| font-family: Arial;",
        "face=\"Times New Roman, serif\"| font-family: Times New Roman, serif;",
        "size=1| font-size: x-small;",
        "size=2| font-size: small;",
        "size=3| font-size: medium;",
        "size=4| font-size: large;",
        "size=5| font-size: x-large;",
        "size=6| font-size: xx-large;",
        "size=7| font-size: xxx-large;",
        "size=12| font-size: xxx-large;",
        "size=0| font-size: x-small;",
        "size=\"+1\"| font-size: large;",
        "size=\"-1\"| font-size: small;",
        "size=\"-5\"| font-size: x-small;",
        "color=red size=2| color: red; font-size: small;"
      })
  void fontAttributes(final String attributes, final String style) {
    // WHEN
    final List<CheckError> errors = analyze("<font " + attributes + ">a</font>");

    // THEN
    Assertions.assertThat(errors)
        .flatExtracting(CheckError::replacements)
        .containsExactly(
            new Replacement(
                "<span style=\"" + style + "\">a</span>",
                "<span style=\"" + style + "\">...</span>",
                true));
  }

  @DisplayName("should not convert automatically a font with a doubtful attribute")
  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "color=\"#12345\"| <span style=\"color: #12345;\">a</span>",
        "color=\"light blue\"| <span style=\"color: light blue;\">a</span>",
        "color=\"\"| <span>a</span>",
        "color| <span>a</span>",
        "size=big| <span style=\"font-size: big;\">a</span>",
        "size=100| <span style=\"font-size: 100;\">a</span>",
        "face=\"{{Font}}\"| <span style=\"font-family: {{Font}};\">a</span>",
        "class=x color=red| <span class=x style=\"color: red;\">a</span>",
        "id=\"y\"| <span id=\"y\">a</span>"
      })
  void doubtfulFontAttributes(final String attributes, final String replacement) {
    Assertions.assertThat(analyze("<font " + attributes + ">a</font>"))
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::text, Replacement::automatic)
        .containsExactly(Assertions.tuple(replacement, false));
  }

  @DisplayName("should add the converted declarations before the existing style")
  @Test
  void fontWithStyle() {
    Assertions.assertThat(analyze("<font style='font-family: \"A B\"; x: y' color=red>a</font>"))
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::text, Replacement::automatic)
        .containsExactly(
            Assertions.tuple(
                "<span style=\"color: red; font-family: 'A B'; x: y\">a</span>", true));
  }

  @DisplayName("should keep a style alone as it is")
  @Test
  void fontWithStyleOnly() {
    Assertions.assertThat(analyze("<font style=\"color: red\">a</font>"))
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::text, Replacement::automatic)
        .containsExactly(Assertions.tuple("<span style=\"color: red\">a</span>", true));
  }

  @DisplayName("should remove a font without attributes")
  @Test
  void fontWithoutAttributes() {
    Assertions.assertThat(analyze("<font>a</font>"))
        .containsExactly(error(0, 14, new Replacement("a", "Remove font tags", true)));
  }

  @DisplayName("should not convert font tags automatically outside the main namespace")
  @ParameterizedTest
  @ValueSource(strings = {"<font color=red>a</font>", "<font>a</font>"})
  void fontOutsideMainNamespace(final String text) {
    Assertions.assertThat(
            algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("User:Test", text)))
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::automatic)
        .containsExactly(false);
  }

  @DisplayName("should not convert a font automatically on several lines or in a table cell")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<font color=red>a\nb</font>",
        "{|\n|<font color=red>a</font>\n|}",
        "{|\n!<font color=red>a</font>\n|}"
      })
  void fontNotAutomatic(final String text) {
    Assertions.assertThat(analyze(text))
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::automatic)
        .containsExactly(false);
  }

  @DisplayName("should report the span around a font without any suggestion")
  @Test
  void fontInSpan() {
    Assertions.assertThat(analyze("a <span class=x> <font color=red>b</font> </span>"))
        .containsExactly(error(2, 49));
  }

  @DisplayName("should convert a font when the span has other content")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<span>x <font color=red>b</font></span>",
        "<span><font color=red>b</font> x</span>",
        "<span></span><font color=red>b</font>"
      })
  void fontInSpanWithOtherContent(final String text) {
    Assertions.assertThat(analyze(text)).flatExtracting(CheckError::replacements).hasSize(1);
  }

  @DisplayName("should suggest a centered div")
  @Test
  void center() {
    Assertions.assertThat(analyze("<center>a</center>"))
        .containsExactly(
            error(
                0,
                18,
                new Replacement(
                    "<div style=\"text-align: center;\">a</div>",
                    "<div style=\"text-align: center;\">...</div>",
                    false)));
  }

  @DisplayName("should keep the attributes of center in the div")
  @Test
  void centerWithAttributes() {
    Assertions.assertThat(analyze("<center class=x style=\"color: red\">a</center>"))
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::text)
        .containsExactly("<div class=x style=\"text-align: center; color: red\">a</div>");
  }

  @DisplayName("should remove center tags around a gallery")
  @Test
  void centerAroundGallery() {
    final String gallery = "\n<gallery>\nFile:A.jpg\n</gallery>\n";

    Assertions.assertThat(analyze("<center>" + gallery + "</center>"))
        .containsExactly(
            error(0, 17 + gallery.length(), new Replacement(gallery, "Remove center tags", true)));
  }

  @DisplayName("should not remove center tags around more than a gallery")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "<center>a<gallery>\nFile:A.jpg\n</gallery></center>",
        "<center><gallery>\nFile:A.jpg\n</gallery>a</center>",
        "<center class=x><gallery>\nFile:A.jpg\n</gallery></center>"
      })
  void centerAroundMoreThanGallery(final String text) {
    Assertions.assertThat(analyze(text))
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::automatic)
        .containsExactly(false);
  }

  @DisplayName("should center the table cell instead of its content")
  @ParameterizedTest
  @CsvSource(
      delimiter = ';',
      quoteCharacter = '`',
      value = {
        "`|`; 3; `| align=\"center\" | `",
        "`| `; 3; `| align=\"center\" | `",
        "`!`; 3; `! align=\"center\" | `",
        "`|x||`; 5; `|| align=\"center\" | `",
        "`| width=10 | `; 3; `| width=10 align=\"center\" | `",
        "`| valign=top |`; 3; `| valign=top align=\"center\" | `"
      })
  void centeredCell(final String cellStart, final int begin, final String expected) {
    final String text = "{|\n" + cellStart + "<center>a</center>\n|}";

    Assertions.assertThat(analyze(text))
        .containsExactly(
            error(
                begin,
                text.indexOf("</center>") + 9,
                new Replacement(expected + "a", expected.stripTrailing() + " ...", true)));
  }

  @DisplayName("should not center an aligned cell or a cell with other content")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{|\n| align=left |<center>a</center>\n|}",
        "{|\n| style=\"text-align: left\" |<center>a</center>\n|}",
        "{|\n|b <center>a</center>\n|}",
        "{|\n|<center>a</center> b\n|}",
        "{|\n|<center class=x>a</center>\n|}"
      })
  void notCenteredCell(final String text) {
    Assertions.assertThat(analyze(text))
        .flatExtracting(CheckError::replacements)
        .extracting(Replacement::automatic)
        .containsExactly(false);
  }

  @DisplayName("should suggest the tags replacing strike")
  @Test
  void strike() {
    Assertions.assertThat(analyze("<strike class=x>a</strike>"))
        .containsExactly(
            error(
                0,
                26,
                new Replacement(
                    "<del class=x>a</del>", "<del>...</del> (for marking an edit)", false),
                new Replacement("<s class=x>a</s>", "<s>...</s> (for anything else)", false)));
  }

  @DisplayName("should suggest the tags replacing tt")
  @Test
  void teletype() {
    Assertions.assertThat(analyze("<tt>a</tt>"))
        .containsExactly(
            error(
                0,
                10,
                new Replacement(
                    "<code>a</code>", "<code>...</code> (preferred for source code)", false),
                new Replacement("<kbd>a</kbd>", "<kbd>...</kbd> (preferred for user input)", false),
                new Replacement("<var>a</var>", "<var>...</var> (preferred for variables)", false),
                new Replacement(
                    "<samp>a</samp>",
                    "<samp>...</samp> (preferred for output, function and tag names, etc.)",
                    false),
                new Replacement(
                    "<span style=\"font-family: monospace;\">a</span>",
                    "<span style=\"font-family: monospace;\">...</span>"
                        + " (preferred for everything else)",
                    false)));
  }

  @DisplayName("should suggest the templates of the legacy configuration")
  @Test
  void legacyTemplates() {
    givenLegacyConfiguration(
        Map.of(
            "error_541_center_templates_frwiki", "centrer||true|generic",
            "error_541_strike_templates_frwiki", "barrer|texte|true",
            "error_541_tt_templates_frwiki", "mono|||modèle"));

    Assertions.assertThat(analyze("<center>a</center>"))
        .flatExtracting(CheckError::replacements)
        .first()
        .isEqualTo(new Replacement("{{centrer|a}}", "{{centrer|...}} (generic)", true));
    Assertions.assertThat(analyze("<strike>a</strike>"))
        .flatExtracting(CheckError::replacements)
        .last()
        .isEqualTo(new Replacement("{{barrer|texte=a}}", "{{barrer|texte=...}}", false));
    Assertions.assertThat(analyze("<tt>a</tt>"))
        .flatExtracting(CheckError::replacements)
        .element(4)
        .isEqualTo(new Replacement("{{mono|a}}", "{{mono|...}} (modèle)", false));
  }

  @DisplayName("should suggest the templates of the YAML configuration instead of the legacy ones")
  @Test
  void yamlTemplates() {
    givenYamlConfiguration(
        Map.of("error_541_strike_templates_frwiki", "old"),
        """
        center_templates:
          - template: centrer
            automatic: true
        strike_templates:
          - template: barrer
            parameter: texte
            explanation: equivalent
        """);

    Assertions.assertThat(analyze("<center>a=b</center>"))
        .flatExtracting(CheckError::replacements)
        .first()
        .isEqualTo(new Replacement("{{centrer|1=a=b}}", "{{centrer|...}}", true));
    Assertions.assertThat(analyze("<strike>a</strike>"))
        .flatExtracting(CheckError::replacements)
        .hasSize(3)
        .last()
        .isEqualTo(
            new Replacement("{{barrer|texte=a}}", "{{barrer|texte=...}} (equivalent)", false));
  }

  @CsvSource(
      delimiter = ';',
      value = {
        "<center>[[a|b]]</center>; true",
        "<center>{{c|d}}</center>; true",
        "<center>[[File:E.jpg|f]]</center>; true",
        "<center>a|b</center>; false",
        "<center class=x>a</center>; false"
      })
  @DisplayName("should use a configured template automatically only when safe")
  @ParameterizedTest
  void automaticTemplate(final String text, final boolean automatic) {
    givenYamlConfiguration(
        Map.of("error_541_prio_frwiki", "3"),
        "center_templates:\n  - template: centrer\n    automatic: true\n");

    Assertions.assertThat(analyze(text))
        .flatExtracting(CheckError::replacements)
        .first()
        .extracting("automatic")
        .isEqualTo(automatic);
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

  private static CheckError error(
      final int begin, final int end, final Replacement... replacements) {
    return new CheckError(ALGORITHM, begin, end, List.of(replacements));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Page", text));
  }
}
