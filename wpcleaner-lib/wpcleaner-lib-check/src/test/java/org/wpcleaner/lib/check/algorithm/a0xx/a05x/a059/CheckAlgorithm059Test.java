package org.wpcleaner.lib.check.algorithm.a0xx.a05x.a059;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;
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
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm059Test {

  private static final int ALGORITHM = 59;
  private static final String HIEROGLYPHS = "<hiero>A1</hiero>";

  @Autowired private CheckAlgorithm059 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenLegacyConfiguration(Map.of());
  }

  @DisplayName("should report breaks at the end of template values")
  @Test
  void detectBreaks() {
    // GIVEN
    final String text =
        """
        {{Infobox|name=King<br>|other=Queen<br />
        |Unnamed<br/>}}
        {{Note|Several<br><br />  <br>  }}
        {{Note|Upper<BR>}}
        {{Note|End</br>}}""";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<br>", "King", replacement("", true)),
            error(text, "<br />", "Queen", replacement("", true)),
            error(text, "<br/>", "Unnamed", replacement("", true)),
            error(text, "<br><br />  <br>", "Several", replacement("", true)),
            error(text, "<BR>", "Upper", replacement("", true)),
            error(text, "</br>", "End", replacement("", true)));
  }

  @DisplayName("should not report breaks that are not at the end of template values")
  @Test
  void ignoreOtherBreaks() {
    // GIVEN
    final String text =
        """
        Text<br>
        {{Note|Line<br>next}}
        {{Note|{{Inner|Value}}<br>text}}
        {{Note|<nowiki><br></nowiki>}}
        {{Note|Name<br>=Value}}
        {{Note|Clear<br clear=all>}}
        {{Note|Value<!-- <br> -->}}""";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report the break of the inner template only")
  @Test
  void detectInnerTemplate() {
    // GIVEN
    final String text = "{{Note|Before {{Inner|Value<br>}}}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "<br>", "Value", replacement("", true)));
  }

  @DisplayName("should keep the comments between the breaks")
  @Test
  void keepComments() {
    // GIVEN
    final String text =
        """
        {{Note|After<br><!--a--> }}
        {{Note|Between<br><!--b--><br><!--c--><br><!--d-->}}
        {{Note|Before<!--e--><br>}}""";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<br>", "After", replacement("", true)),
            error(
                text,
                "<br><!--b--><br><!--c--><br>",
                "Between",
                replacement("<!--b--><!--c-->", true)),
            error(text, "<br>", "Before<!--e-->", replacement("", true)));
  }

  @DisplayName("should not delete automatically breaks with attributes")
  @Test
  void detectAttributes() {
    // GIVEN
    final String text = "{{Note|text=Value<br clear=\"all\"><br>}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "<br clear=\"all\"><br>", "Value", replacement("", false)));
  }

  @DisplayName("should report breaks before hieroglyphs without suggestion")
  @Test
  void detectHieroglyphs() {
    // GIVEN
    final String text =
        String.join(
            "\n",
            "{{Note|Before<br> " + HIEROGLYPHS + " }}",
            "{{Note|Comment<br><!--a-->" + HIEROGLYPHS + HIEROGLYPHS + "}}",
            "{{Note|After" + HIEROGLYPHS + "<br>}}",
            "{{Note|Between<br>" + HIEROGLYPHS + "<br>}}",
            "{{Note|Alone" + HIEROGLYPHS + "}}");

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "<br> ", "Before"),
            error(text, "<br><!--a-->", "Comment"),
            error(text, "<br>", "After" + HIEROGLYPHS, replacement("", true)),
            error(text, "<br>", "Between<br>" + HIEROGLYPHS, replacement("", true)));
  }

  @DisplayName("should delete all the breaks with the global fix")
  @Test
  void fixAll() {
    // GIVEN
    final String text =
        "{{Note|A<br>|b=B<br clear=\"all\">|C<br><!--c--><br>|D<br>" + HIEROGLYPHS + "}}";

    // WHEN
    final GlobalFix fix = algorithm.globalFixes().getFirst();

    // THEN
    Assertions.assertThat(
            fix.fixedText().apply(PageAnalysisTestFactory.createPageAnalysis("Lyon", text)))
        .isEqualTo("{{Note|A|b=B|C<!--c-->|D<br>" + HIEROGLYPHS + "}}");
  }

  @DisplayName("should ignore the templates of the legacy configuration")
  @Test
  void ignoreLegacyTemplates() {
    // GIVEN
    givenLegacyConfiguration(Map.of("error_059_templates_frwiki", "nihongo\nMarriage"));
    final String text = "{{Nihongo|A<br>}}{{marriage|B<br>}}{{Note|C<br>}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "<br>", "C", replacement("", true)));
  }

  @DisplayName("should ignore the templates of the YAML configuration")
  @Test
  void ignoreYamlTemplates() {
    // GIVEN
    givenYamlConfiguration("templates:\n  - Nihongo\n  - Template:Marriage");
    final String text = "{{nihongo|A<br>}}{{Marriage|B<br>}}{{Note|C<br>}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "<br>", "C", replacement("", true)));
  }

  @DisplayName("should use only the YAML configuration when it exists")
  @Test
  void ignoreLegacyWithYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_059_prio_frwiki", "3", "error_059_templates_frwiki", "Nihongo"),
                Map.of(),
                "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse("templates: []"))));
    final String text = "{{Nihongo|A<br>}}";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "<br>", "A", replacement("", true)));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Lyon", text));
  }

  private static Replacement replacement(final String text, final boolean automatic) {
    return new Replacement(text, automatic);
  }

  private static CheckError error(
      final String text,
      final String reported,
      final String before,
      final Replacement... replacements) {
    final int begin = text.indexOf(before + reported) + before.length();
    return new CheckError(ALGORITHM, begin, begin + reported.length(), Arrays.asList(replacements));
  }

  private void givenLegacyConfiguration(final Map<String, String> parameters) {
    final Map<String, String> properties = new HashMap<>(parameters);
    properties.put("error_059_prio_frwiki", "3");
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private void givenYamlConfiguration(final String yaml) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of("error_059_prio_frwiki", "3"), Map.of(), "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));
  }
}
