package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a084;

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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.TableOfContentsEdit;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm084Test {

  private static final int ALGORITHM = 84;
  private static final Replacement DELETE = new Replacement("", "Delete section", false);

  @Autowired private CheckAlgorithm084 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of());
  }

  @DisplayName("should report a section without content followed by a title of the same level")
  @Test
  void reportEmptySection() {
    Assertions.assertThat(analyze("== a ==\n\n== b ==\nc"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 9, List.of(DELETE, new TableOfContentsEdit())));
  }

  @DisplayName("should report a section without content followed by a title of a lower level")
  @Test
  void reportEmptySectionBeforeLowerTitle() {
    Assertions.assertThat(analyze("x\n== a ==\n= b =\nc"))
        .containsExactly(new CheckError(ALGORITHM, 2, 10, List.of(DELETE)));
  }

  @DisplayName("should report the last section without content")
  @Test
  void reportLastEmptySection() {
    Assertions.assertThat(analyze("x\n== a ==\n \n"))
        .containsExactly(new CheckError(ALGORITHM, 2, 12, List.of(DELETE)));
  }

  @DisplayName("should report a section containing only comments, up to the first comment")
  @Test
  void reportSectionWithComments() {
    Assertions.assertThat(analyze("== a == <!-- b -->\n<!-- c -->\n== d ==\ne"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 8, List.of(DELETE, new TableOfContentsEdit())));
  }

  @DisplayName("should not report a section with content")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "== a ==\nb\n== c ==\nd",
        "== a ==\n<!-- b --> c\n== d ==\ne",
        "== a ==\n<ref>b</ref>\n== c ==\nd",
        "== a ==\n{{b}}\n== c ==\nd",
        "== a ==\n[[Catégorie:B]]"
      })
  void ignoreSectionWithContent(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should not report a section followed by a subsection")
  @Test
  void ignoreSectionWithSubsection() {
    Assertions.assertThat(analyze("= a =\n== b ==\nc")).isEmpty();
  }

  @DisplayName("should report titles of level 1")
  @Test
  void reportLevel1() {
    Assertions.assertThat(analyze("= a =\n= b =\nc"))
        .containsExactly(
            new CheckError(ALGORITHM, 0, 6, List.of(DELETE, new TableOfContentsEdit())));
  }

  @DisplayName("should not report titles of level 3 or more by default")
  @Test
  void ignoreLevel3() {
    Assertions.assertThat(analyze("== a ==\n=== b ===\n=== c ===\nd")).isEmpty();
  }

  @DisplayName("should report titles up to the level of the legacy parameter")
  @Test
  void reportLevelFromLegacyParameter() {
    givenConfiguration(Map.of("error_084_level_frwiki", "3"));

    Assertions.assertThat(analyze("== a ==\n=== b ===\n=== c ===\n==== d ====\n== e ==\nf"))
        .containsExactly(
            new CheckError(ALGORITHM, 8, 18, List.of(DELETE, new TableOfContentsEdit())));
  }

  @DisplayName("should keep the default level when the legacy parameter is not a number")
  @Test
  void ignoreInvalidLevel() {
    givenConfiguration(Map.of("error_084_level_frwiki", "x"));

    Assertions.assertThat(analyze("== a ==\n=== b ===\n=== c ===\nd")).isEmpty();
  }

  @DisplayName("should suggest the texts of the legacy parameter")
  @Test
  void suggestTextsFromLegacyParameter() {
    givenConfiguration(Map.of("error_084_texts_frwiki", "{{…}}\n{{Section vide|date=2026}}"));

    Assertions.assertThat(analyze("== a ==\n\n== b ==\nc"))
        .containsExactly(
            new CheckError(
                ALGORITHM,
                0,
                9,
                List.of(
                    new Replacement("== a ==\n{{…}}\n\n", "Add {{…}}", false),
                    new Replacement(
                        "== a ==\n{{Section vide|date=2026}}\n\n",
                        "Add {{Section vide|date=2026}}",
                        false),
                    DELETE,
                    new TableOfContentsEdit())));
  }

  @DisplayName("should read the parameters from YAML instead of the legacy ones")
  @Test
  void readYamlParameters() {
    final String yaml =
        """
        level: 3
        texts:
          - "{{Section vide}}"
        """;
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(
                    "error_084_prio_frwiki", "3",
                    "error_084_level_frwiki", "1",
                    "error_084_texts_frwiki", "{{…}}"),
                Map.of(),
                "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));

    Assertions.assertThat(analyze("== a ==\n=== b ===\n=== c ===\nd"))
        .containsExactly(
            new CheckError(
                ALGORITHM,
                8,
                18,
                List.of(
                    new Replacement(
                        "=== b ===\n{{Section vide}}\n\n", "Add {{Section vide}}", false),
                    DELETE,
                    new TableOfContentsEdit())));
  }

  private void givenConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }
}
