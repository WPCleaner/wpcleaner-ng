package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a092;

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
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.TableOfContentsEdit;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm092Test {

  private static final int ALGORITHM = 92;
  private static final String FIRST_TITLE = "First title";
  private static final String KEPT_TITLE = "Kept title";

  @Autowired private CheckAlgorithm092 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of());
  }

  @DisplayName("should report a title already used at the same level, with the first one")
  @Test
  void reportDuplicateTitle() {
    Assertions.assertThat(analyze("== a ==\nb\n== c ==\nd\n== a ==\ne"))
        .containsExactly(edit(20, 27, 0, 7));
  }

  @DisplayName("should report each duplicate with the first title")
  @Test
  void reportEachDuplicate() {
    Assertions.assertThat(analyze("== a ==\nb\n== c ==\nd\n== a ==\ne\n== c ==\nf\n== a ==\ng"))
        .containsExactly(edit(20, 27, 0, 7), edit(30, 37, 10, 17), edit(40, 47, 0, 7));
  }

  @DisplayName("should report a title differing only by a final colon")
  @Test
  void reportTitleWithColon() {
    Assertions.assertThat(analyze("== a : ==\nb\n== a ==\nc")).containsExactly(edit(12, 19, 0, 9));
  }

  @DisplayName("should not report titles that are not duplicated in the same parent section")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "== a ==\nb\n== c ==\nd",
        "== a ==\nb\n=== a ===\nc",
        "== a ==\n=== b ===\nx\n== c ==\n=== b ===\ny",
        "== a ==\n=== b ===\nx\n= c =\n=== b ===\ny",
        "== a ==\nb\n== a b ==\nc",
        "== a: b ==\nc\n== a ==\nd"
      })
  void ignoreDifferentTitles(final String text) {
    Assertions.assertThat(analyze(text)).isEmpty();
  }

  @DisplayName("should report titles duplicated in the same parent section, after subsections")
  @Test
  void reportDuplicateAfterSubsection() {
    Assertions.assertThat(analyze("== a ==\n=== b ===\nx\n==== c ====\ny\n=== b ===\nz"))
        .containsExactly(edit(34, 43, 8, 17));
  }

  @DisplayName("should not report titles in talk pages")
  @Test
  void ignoreTalkPage() {
    Assertions.assertThat(
            algorithm.analyze(
                PageAnalysisTestFactory.createPageAnalysis(
                    "Discussion utilisateur:Paris", "== a ==\nb\n== a ==\nc")))
        .isEmpty();
  }

  @DisplayName("should suggest to delete an empty duplicate section")
  @Test
  void deleteEmptySecondSection() {
    Assertions.assertThat(analyze("== a ==\nb\n== a ==\n\n== c ==\nd"))
        .containsExactly(deletion(10, 19, true, 0, 7));
  }

  @DisplayName("should suggest to delete a duplicate section repeating the first section")
  @Test
  void deleteRepeatedSecondSection() {
    Assertions.assertThat(analyze("== a ==\nb\nc\n== a ==\nb\n"))
        .containsExactly(deletion(12, 22, true, 0, 7));
  }

  @DisplayName("should suggest to delete an empty first section")
  @Test
  void deleteEmptyFirstSection() {
    Assertions.assertThat(analyze("== a ==\n\n== a ==\nb"))
        .containsExactly(deletion(0, 9, true, 9, 16));
  }

  @DisplayName("should suggest to delete a first section repeated by the second section")
  @Test
  void deleteRepeatedFirstSection() {
    Assertions.assertThat(analyze("== a ==\nb\n== a ==\nb\nc"))
        .containsExactly(deletion(0, 10, true, 10, 17));
  }

  @DisplayName("should keep the final categories of a deleted section")
  @Test
  void keepCategories() {
    Assertions.assertThat(analyze("== a ==\nb\n== a ==\n[[Catégorie:X]]\n"))
        .containsExactly(deletion(10, 18, true, 0, 7));
  }

  @DisplayName("should not suggest to delete a section with a different content")
  @Test
  void keepDifferentSections() {
    Assertions.assertThat(analyze("== a ==\nb\n== a ==\nc\n[[Catégorie:X]]"))
        .containsExactly(edit(10, 17, 0, 7));
  }

  @DisplayName("should not suggest to delete a section when the titles are not consecutive")
  @Test
  void keepNotConsecutiveSections() {
    Assertions.assertThat(analyze("== a ==\nb\n=== c ===\nd\n== a ==\n"))
        .containsExactly(edit(22, 29, 0, 7));
  }

  @DisplayName("should not suggest to delete a section when the previous title has another level")
  @Test
  void keepSectionsOfOtherLevels() {
    Assertions.assertThat(analyze("== a ==\nb\n=== a ===\n\n== a ==\nc"))
        .containsExactly(edit(21, 28, 0, 7));
  }

  @DisplayName("should report a chain of empty duplicate sections once per section")
  @Test
  void reportChainOnce() {
    Assertions.assertThat(analyze("== a ==\nb\n== a ==\n\n== a ==\nc"))
        .containsExactly(deletion(10, 19, true, 0, 7));
  }

  @DisplayName("should not delete automatically sections whose titles differ")
  @Test
  void deleteSectionsWithDifferentTitles() {
    Assertions.assertThat(analyze("== a ==\nb\n== a: ==\n"))
        .containsExactly(deletion(10, 19, false, 0, 7));
  }

  @DisplayName("should not delete automatically sections in pages with include areas")
  @Test
  void deleteWithIncludeAreas() {
    Assertions.assertThat(analyze("<noinclude>x</noinclude>\n== a ==\nb\n== a ==\n"))
        .containsExactly(deletion(35, 43, false, 25, 32));
  }

  @DisplayName("should not delete automatically sections outside the main namespace")
  @Test
  void deleteOutsideMainNamespace() {
    Assertions.assertThat(
            algorithm.analyze(
                PageAnalysisTestFactory.createPageAnalysis(
                    "Utilisateur:Paris", "== a ==\nb\n== a ==\n")))
        .containsExactly(deletion(10, 18, false, 0, 7));
  }

  @DisplayName("should report only consecutive titles with the legacy parameter")
  @Test
  void reportOnlyConsecutiveFromLegacyParameter() {
    givenConfiguration(Map.of("error_092_only_consecutive_frwiki", "true"));

    Assertions.assertThat(analyze("== a ==\nb\n== c ==\nd\n== a ==\ne\n=== f ===\ng\n== a ==\nh"))
        .containsExactly(edit(42, 49, 20, 27));
  }

  @DisplayName("should report titles up to the level of the legacy parameter")
  @Test
  void reportMaxLevelFromLegacyParameter() {
    givenConfiguration(Map.of("error_092_max_level_frwiki", "2"));

    Assertions.assertThat(analyze("== a ==\n=== b ===\nc\n=== b ===\nd\n== a ==\ne"))
        .containsExactly(edit(32, 39, 0, 7));
  }

  @DisplayName(
      "should report titles of all levels when the level of the legacy parameter is invalid")
  @ParameterizedTest
  @ValueSource(strings = {"-1", "99999999999", "two"})
  void ignoreInvalidMaxLevelFromLegacyParameter(final String maxLevel) {
    givenConfiguration(Map.of("error_092_max_level_frwiki", maxLevel));

    Assertions.assertThat(analyze("== a ==\n=== b ===\nc\n=== b ===\nd"))
        .containsExactly(edit(20, 29, 8, 17));
  }

  @DisplayName("should read the parameters from YAML instead of the legacy ones")
  @Test
  void readYamlParameters() {
    final String yaml =
        """
        max_level:
          - 3
        only_consecutive: true
        """;
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of(
                    "error_092_prio_frwiki", "3",
                    "error_092_max_level_frwiki", "1",
                    "error_092_only_consecutive_frwiki", "false"),
                Map.of(),
                "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse(yaml))));

    Assertions.assertThat(
            analyze(
                "== a ==\nb\n== c ==\nd\n== a ==\ne\n=== f ===\ng\n=== f ===\nh\n==== i ====\nj\n==== i ====\nk"))
        .containsExactly(edit(42, 51, 30, 39));
  }

  private static CheckError edit(
      final int begin, final int end, final int firstBegin, final int firstEnd) {
    return new CheckError(
        ALGORITHM,
        begin,
        end,
        CheckErrorStatus.ERROR,
        List.of(new TableOfContentsEdit()),
        List.of(new RelatedArea(firstBegin, firstEnd, FIRST_TITLE)));
  }

  private static CheckError deletion(
      final int begin,
      final int end,
      final boolean automatic,
      final int keptBegin,
      final int keptEnd) {
    return new CheckError(
        ALGORITHM,
        begin,
        end,
        CheckErrorStatus.ERROR,
        List.of(new Replacement("", "Delete section", automatic)),
        List.of(new RelatedArea(keptBegin, keptEnd, KEPT_TITLE)));
  }

  private void givenConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }
}
