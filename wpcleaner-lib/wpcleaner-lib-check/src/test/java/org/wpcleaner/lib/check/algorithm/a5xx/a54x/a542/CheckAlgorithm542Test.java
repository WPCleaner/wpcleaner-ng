package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a542;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.HashMap;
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
class CheckAlgorithm542Test {

  private static final int ALGORITHM = 542;
  private static final String EMPTY = "<ref></ref>";
  private static final String CLOSED = "<ref />";
  private static final String REF_A = "<ref>A</ref>";
  private static final String REF_B = "<ref name=\"b\" />";
  private static final String SEPARATOR = "{{,}}";

  @Autowired private CheckAlgorithm542 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report empty references")
  @Test
  void detectEmptyReferences() {
    // GIVEN
    final String text =
        String.join(
            "\n",
            "One" + EMPTY + " next",
            "Two" + CLOSED + " next",
            "Three<ref/> next",
            "Four<REF>   </REF> next",
            "Five<ref>",
            "</ref> next");

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, EMPTY, "One"),
            error(text, CLOSED, "Two"),
            error(text, "<ref/>", "Three"),
            error(text, "<REF>   </REF>", "Four"),
            error(text, "<ref>\n</ref>", "Five"));
  }

  @DisplayName("should not report references with content, attributes or in ignored areas")
  @Test
  void ignoreOtherReferences() {
    // GIVEN
    final String text =
        String.join(
            "\n",
            "Content" + REF_A,
            "Named" + REF_B,
            "Group<ref group=\"n\"></ref>",
            "Commented<ref><!-- todo --></ref>",
            "Space<ref>\u00a0</ref>",
            "Nowiki<nowiki><ref></ref></nowiki>",
            "Comment<!-- <ref /> -->",
            "Unclosed<ref>",
            "",
            "Alone</ref>",
            "<references />");

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should remove the separation with the following reference")
  @Test
  void removeWithFollowingSeparation() {
    // GIVEN
    final String text =
        String.join(
            "\n\n",
            "Space" + EMPTY + " " + REF_A,
            "Line" + EMPTY + "\n" + REF_A,
            "Entity" + EMPTY + "&nbsp;" + REF_A,
            "Point" + EMPTY + ". " + REF_A,
            "Italic" + EMPTY + "''" + REF_A);

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, EMPTY + " ", "Space"),
            error(text, EMPTY + "\n", "Line"),
            error(text, EMPTY + "&nbsp;", "Entity"),
            error(text, EMPTY, "Point"),
            error(text, EMPTY, "Italic"));
  }

  @DisplayName("should remove the separation with the previous reference")
  @Test
  void removeWithPreviousSeparation() {
    // GIVEN
    final String text =
        String.join(
            "\n\n",
            "Space" + REF_A + " " + EMPTY + " " + REF_B,
            "Comma" + REF_A + ", " + EMPTY,
            "Before" + REF_A + ". " + EMPTY + " " + REF_B,
            "Several" + REF_A + " " + EMPTY + " " + CLOSED + " " + REF_B,
            "Twice" + EMPTY + " " + REF_A + " " + CLOSED,
            "Only" + EMPTY + " " + CLOSED);

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, " " + EMPTY, "Space"),
            error(text, EMPTY, "Comma"),
            error(text, EMPTY + " ", "Before"),
            error(text, " " + EMPTY + " " + CLOSED, "Several"),
            error(text, EMPTY + " ", "Twice"),
            error(text, " " + CLOSED, "Twice"),
            error(text, EMPTY + " " + CLOSED, "Only"));
  }

  @DisplayName("should not remove a paragraph break")
  @Test
  void keepParagraphBreak() {
    // GIVEN
    final String text = "First" + EMPTY + "\n\n" + REF_A + "\n\n" + EMPTY;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, EMPTY, "First"), error(text, EMPTY, "A</ref>"));
  }

  @DisplayName("should use the separator of the legacy configuration")
  @Test
  void useLegacySeparator() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_542_separator_frwiki", SEPARATOR));
    final String text = "Text" + REF_A + SEPARATOR + EMPTY;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, SEPARATOR + EMPTY, "Text"));
  }

  @DisplayName("should not remove the separator without configuration")
  @Test
  void keepUnknownSeparator() {
    // GIVEN
    final String text = "Text" + REF_A + SEPARATOR + EMPTY;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, EMPTY, "Text"));
  }

  @DisplayName("should use the YAML configuration instead of the legacy one")
  @Test
  void useYamlSeparator() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_542_prio_frwiki", "3", "error_542_separator_frwiki", ";;"),
                Map.of(),
                "frwiki")
            .withParameters(
                Map.of(ALGORITHM, CheckAlgorithmParameters.parse("separator: \"{{,}}\""))));
    final String text = "Text" + REF_A + SEPARATOR + EMPTY;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, SEPARATOR + EMPTY, "Text"));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Lyon", text));
  }

  private static CheckError error(final String text, final String match, final String after) {
    final int begin = text.indexOf(match, text.indexOf(after));
    return new CheckError(
        ALGORITHM, begin, begin + match.length(), List.of(new Replacement("", false)));
  }

  private void givenLegacyConfiguration(final Map<String, String> parameters) {
    final Map<String, String> properties = new HashMap<>(parameters);
    properties.put("error_542_prio_frwiki", "3");
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }
}
