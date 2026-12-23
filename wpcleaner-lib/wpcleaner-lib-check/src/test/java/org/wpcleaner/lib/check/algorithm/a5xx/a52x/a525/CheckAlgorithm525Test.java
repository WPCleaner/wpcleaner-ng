package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a525;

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
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm525Test {

  private static final int ALGORITHM = 525;
  private static final String REMOVE_LABEL = "Remove <span> tags";
  private static final Information USE_ANCHOR_TEMPLATE = new Information("Use an anchor template?");

  @Autowired private CheckAlgorithm525 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private WPCleanerConfigurationRepository wpcleanerRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
    givenWPCleanerConfiguration(Map.of());
  }

  @DisplayName("should report span tags without attributes and suggest removing them")
  @Test
  void reportSpanWithoutAttributes() {
    // GIVEN
    final String text = "a <span>b</span> c <SPAN >d</SPAN > e <span/> f <span />";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<span>b</span>", removal("b", true)),
            error(text, "<SPAN >d</SPAN >", removal("d", true)),
            error(text, "<span/>", new Replacement("", false)),
            error(text, "<span />", new Replacement("", false)));
  }

  @DisplayName(
      "should not report spans with useful attributes, outside articles or in ignored areas")
  @Test
  void ignoreUsefulSpans() {
    // GIVEN
    final String text =
        "<span style=\"color:red\">a</span> <span lang=\"en\">b</span>"
            + " <span dir=\"rtl\">c</span> <span title=\"t\" id=\"i\">d</span>"
            + " <nowiki><span>e</span></nowiki> <pre><span>f</span></pre> <span>g";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);
    final List<CheckError> otherErrors = analyze("Utilisateur:Paris", "<span>a</span>");

    // THEN
    Assertions.assertThat(errors).isEmpty();
    Assertions.assertThat(otherErrors).isEmpty();
  }

  @DisplayName("should report attributes redundant with the language and direction of the wiki")
  @Test
  void reportDefaultsOfWiki() {
    // GIVEN
    final String text =
        "<span lang=\"FR\">a</span> <span dir=\"ltr\">b</span> <span lang=\"\">c</span>"
            + " <span dir=\" LTR \" lang=\"fr\">d</span>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<span lang=\"FR\">a</span>", removal("a", false)),
            error(text, "<span dir=\"ltr\">b</span>", removal("b", false)),
            error(text, "<span lang=\"\">c</span>", removal("c", false)),
            error(text, "<span dir=\" LTR \" lang=\"fr\">d</span>", removal("d", false)));
  }

  @DisplayName("should report garbage left by the translation tool, automatically")
  @Test
  void reportTranslationToolGarbage() {
    // GIVEN
    final String text =
        "<span class=\"cx-segment\" data-segmentid=\"1\">a</span>"
            + " <span contenteditable=\"false\">b</span>"
            + " <span class=\"cx-segment other\">c</span>"
            + " <span class=\"cx-segment\" id=\"x\">d</span>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(
                text,
                "<span class=\"cx-segment\" data-segmentid=\"1\">a</span>",
                removal("a", true)),
            error(text, "<span contenteditable=\"false\">b</span>", removal("b", true)),
            warning(text, "<span class=\"cx-segment other\">c</span>", removal("c", false)),
            warning(
                text,
                "<span class=\"cx-segment\" id=\"x\">d</span>",
                USE_ANCHOR_TEMPLATE,
                removal("d", false)));
  }

  @DisplayName("should report spans with a class only as warnings, without automatic removal")
  @Test
  void reportSpanWithClassAsWarning() {
    // GIVEN
    final String text = "<span class=\"x\">a</span>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors).containsExactly(warning(text, text, removal("a", false)));
  }

  @DisplayName("should only report the outermost useless span")
  @Test
  void reportOutermostSpan() {
    // GIVEN
    final String text = "<span><span>a</span></span> <span style=\"x\"><span>b</span></span>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<span><span>a</span></span>", removal("<span>a</span>", true)),
            error(text, "<span>b</span>", removal("b", true)));
  }

  @DisplayName("should trim the content of a span ending a reference")
  @Test
  void trimContentBeforeEndOfReference() {
    // GIVEN
    final String text =
        "<ref><span> a </span></ref> <ref>b <span> c </span> d</ref> <span> e </span><ref>f</ref>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<span> a </span>", removal("a", true)),
            error(text, "<span> c </span>", removal(" c ", true)),
            error(text, "<span> e </span>", removal(" e ", true)));
  }

  @DisplayName(
      "should report a span with an identifier as a warning, suggesting an anchor template")
  @Test
  void suggestAnchorTemplateWithoutConfiguration() {
    // GIVEN
    final String text = "<span id=\"a\">b</span> <span id=\"c\" class=\"d\">e</span>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            warning(text, "<span id=\"a\">b</span>", USE_ANCHOR_TEMPLATE, removal("b", false)),
            warning(
                text,
                "<span id=\"c\" class=\"d\">e</span>",
                USE_ANCHOR_TEMPLATE,
                removal("e", false)));
  }

  @DisplayName("should replace a span with an identifier by the general anchor templates")
  @Test
  void replaceWithGeneralAnchorTemplates() {
    // GIVEN
    givenWPCleanerConfiguration(
        Map.of("general_anchor_templates", "Ancre|nom|true\nAnchor|1|false\nOther"));
    final String text =
        "<span id=\"a\">b</span> <span id=\"mw-c\">d</span> <span id=\"cite_e\">f</span>"
            + " <span id=\"g\" class=\"h\">i</span>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            warning(
                text,
                "<span id=\"a\">b</span>",
                new Replacement("{{Ancre|nom=a}}b", true),
                new Replacement("{{Anchor|a}}b", false),
                new Replacement("{{Other|a}}b", false),
                removal("b", false)),
            warning(
                text,
                "<span id=\"mw-c\">d</span>",
                new Replacement("{{Ancre|nom=mw-c}}d", false),
                new Replacement("{{Anchor|mw-c}}d", false),
                new Replacement("{{Other|mw-c}}d", false),
                removal("d", false)),
            warning(
                text,
                "<span id=\"cite_e\">f</span>",
                new Replacement("{{Ancre|nom=cite_e}}f", false),
                new Replacement("{{Anchor|cite_e}}f", false),
                new Replacement("{{Other|cite_e}}f", false),
                removal("f", false)),
            warning(
                text,
                "<span id=\"g\" class=\"h\">i</span>",
                new Replacement("{{Ancre|nom=g}}i", false),
                new Replacement("{{Anchor|g}}i", false),
                new Replacement("{{Other|g}}i", false),
                removal("i", false)));
  }

  @DisplayName("should prefer the anchor templates of the algorithm, from legacy properties")
  @Test
  void replaceWithLegacyAnchorTemplates() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_525_anchor_templates_frwiki", "Anchor|name|true"));
    givenWPCleanerConfiguration(Map.of("general_anchor_templates", "Ancre|1|true"));
    final String text = "<span id=\"a\">b</span>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            warning(text, text, new Replacement("{{Anchor|name=a}}b", true), removal("b", false)));
  }

  @DisplayName("should prefer the anchor templates of the algorithm, from YAML")
  @Test
  void replaceWithYamlAnchorTemplates() {
    // GIVEN
    final String yaml =
        """
        anchor_templates:
          - template: Anchor
            parameter: name
            automatic: true
          - template: Ancre
        """;
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_525_anchor_templates_frwiki", "Legacy"), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
    givenWPCleanerConfiguration(Map.of("general_anchor_templates", "General|1|true"));
    final String text = "<span id=\"a\">b</span>";

    // WHEN
    final List<CheckError> errors = analyze("Paris", text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            warning(
                text,
                text,
                new Replacement("{{Anchor|name=a}}b", true),
                new Replacement("{{Ancre|a}}b", false),
                removal("b", false)));
  }

  private List<CheckError> analyze(final String title, final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(title, text));
  }

  private void givenLegacyConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private void givenWPCleanerConfiguration(final Map<String, String> properties) {
    wpcleanerRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, new WPCleanerConfiguration(properties, Map.of()));
  }

  private static Replacement removal(final String text, final boolean automatic) {
    return new Replacement(text, REMOVE_LABEL, automatic);
  }

  private static CheckError error(
      final String text, final String found, final Suggestion... suggestions) {
    final int begin = text.indexOf(found);
    return new CheckError(ALGORITHM, begin, begin + found.length(), List.of(suggestions));
  }

  private static CheckError warning(
      final String text, final String found, final Suggestion... suggestions) {
    final int begin = text.indexOf(found);
    return new CheckError(
        ALGORITHM,
        begin,
        begin + found.length(),
        CheckErrorStatus.WARNING,
        List.of(suggestions),
        List.of());
  }
}
