package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithmRegistryTest {

  private static final WikiDefinition WIKI = WikipediaDefinitions.FR;
  private static final String HEAD = "Lien interne vers le titre de l’article";

  @Autowired private CheckAlgorithmRegistry registry;
  @Autowired private CheckWikiConfigurationRepository configurationRepository;

  @BeforeEach
  void setUp() {
    configurationRepository.logout(new ConnectedUser(false, WIKI, "", false, List.of(), List.of()));
  }

  @DisplayName("should find the algorithms by their number")
  @Test
  void findAlgorithm() {
    // GIVEN
    final int number = 48;

    // WHEN
    final Optional<CheckAlgorithm> algorithm = registry.findAlgorithm(number);

    // THEN
    Assertions.assertThat(algorithm).map(CheckAlgorithm::number).contains(number);
    Assertions.assertThat(registry.findAlgorithm(0)).isEmpty();
  }

  @DisplayName("should name the algorithms with their number")
  @Test
  void name() {
    // GIVEN
    final CheckAlgorithm algorithm = registry.findAlgorithm(48).orElseThrow();

    // WHEN
    final String name = algorithm.name();

    // THEN
    Assertions.assertThat(name).isEqualTo("Error No. 48");
  }

  @DisplayName("should give the algorithms active on the wiki")
  @Test
  void getActiveAlgorithms() {
    // GIVEN
    givenConfiguration(Map.of("error_048_prio_frwiki", "3"));

    // WHEN
    final List<CheckAlgorithm> algorithms = registry.getActiveAlgorithms(WIKI);

    // THEN
    Assertions.assertThat(algorithms).extracting(CheckAlgorithm::number).containsExactly(48);
  }

  @DisplayName("should not give the algorithms deactivated on the wiki")
  @Test
  void getActiveAlgorithmsWhenDeactivated() {
    // GIVEN
    givenConfiguration(Map.of("error_048_prio_frwiki", "0"));

    // WHEN
    final List<CheckAlgorithm> algorithms = registry.getActiveAlgorithms(WIKI);

    // THEN
    Assertions.assertThat(algorithms).isEmpty();
  }

  @DisplayName("should not give the algorithms without configuration on the wiki")
  @Test
  void getActiveAlgorithmsWithoutConfiguration() {
    // WHEN
    final List<CheckAlgorithm> algorithms = registry.getActiveAlgorithms(WIKI);

    // THEN
    Assertions.assertThat(algorithms).isEmpty();
  }

  @DisplayName("should not give the algorithms whose whitelist contains the analyzed page")
  @Test
  void getActiveAlgorithmsForWhitelistedPage() {
    // GIVEN
    configurationRepository.setConfiguration(
        WIKI,
        CheckWikiConfiguration.of(Map.of("error_048_prio_frwiki", "3"), Map.of(), "frwiki")
            .withWhitelists(_ -> Set.of(new PageTitle(0, "Paris"))));

    // WHEN
    final List<CheckAlgorithm> whitelistedAlgorithms =
        registry.getActiveAlgorithms(PageAnalysisTestFactory.createPageAnalysis("Paris", ""));
    final List<CheckAlgorithm> otherAlgorithms =
        registry.getActiveAlgorithms(PageAnalysisTestFactory.createPageAnalysis("Lyon", ""));

    // THEN
    Assertions.assertThat(whitelistedAlgorithms).isEmpty();
    Assertions.assertThat(otherAlgorithms).extracting(CheckAlgorithm::number).containsExactly(48);
  }

  @DisplayName("should give the algorithms whose whitelist contains the analyzed page")
  @Test
  void getWhitelistedAlgorithms() {
    // GIVEN
    final PageTitle paris = new PageTitle(0, "Paris");
    final Map<Integer, Set<PageTitle>> whitelists =
        Map.of(48, Set.of(paris), 64, Set.of(paris, new PageTitle(0, "Lyon")));
    configurationRepository.setConfiguration(
        WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_048_prio_frwiki", "0", "error_064_prio_frwiki", "3"),
                Map.of(),
                "frwiki")
            .withWhitelists(configuration -> whitelists.get(configuration.number())));

    // WHEN / THEN
    Assertions.assertThat(getWhitelistedNumbers("Paris")).containsExactlyInAnyOrder(48, 64);
    Assertions.assertThat(getWhitelistedNumbers("Lyon")).containsExactly(64);
    Assertions.assertThat(getWhitelistedNumbers("Nice")).isEmpty();
  }

  @DisplayName("should use the new whitelists when the configuration changes")
  @Test
  void getWhitelistedAlgorithmsAfterConfigurationChange() {
    // GIVEN
    final CheckWikiConfiguration configuration =
        CheckWikiConfiguration.of(Map.of("error_048_prio_frwiki", "3"), Map.of(), "frwiki");
    configurationRepository.setConfiguration(
        WIKI, configuration.withWhitelists(_ -> Set.of(new PageTitle(0, "Paris"))));
    Assertions.assertThat(getWhitelistedNumbers("Paris")).containsExactly(48);

    // WHEN
    configurationRepository.setConfiguration(WIKI, configuration);

    // THEN
    Assertions.assertThat(getWhitelistedNumbers("Paris")).isEmpty();
  }

  private List<Integer> getWhitelistedNumbers(final String title) {
    return registry
        .getWhitelistedAlgorithms(PageAnalysisTestFactory.createPageAnalysis(title, ""))
        .stream()
        .map(CheckAlgorithm::number)
        .toList();
  }

  @DisplayName("should report the text of the errors by default")
  @Test
  void reportedText() {
    // GIVEN
    final CheckAlgorithm algorithm = registry.findAlgorithm(48).orElseThrow();
    final PageAnalysis analysis =
        PageAnalysisTestFactory.createPageAnalysis("Paris", "A [[Paris]].");

    // WHEN
    final String text = algorithm.reportedText(analysis, new CheckError(48, 2, 11, List.of()));

    // THEN
    Assertions.assertThat(text).isEqualTo("[[Paris]]");
  }

  @DisplayName("should name the algorithms with their short description on the wiki")
  @Test
  void getName() {
    // GIVEN
    givenConfiguration(Map.of("error_048_prio_frwiki", "3", "error_048_head_frwiki", HEAD));
    final CheckAlgorithm algorithm = registry.findAlgorithm(48).orElseThrow();

    // WHEN
    final String name = registry.getName(WIKI, algorithm);

    // THEN
    Assertions.assertThat(name).isEqualTo(HEAD);
  }

  @DisplayName("should decode the HTML entities in the short description")
  @Test
  void getNameWithHtmlEntities() {
    // GIVEN
    givenConfiguration(
        Map.of(
            "error_048_prio_frwiki",
            "3",
            "error_048_head_frwiki",
            "&lt;math&gt; &amp;amp; &quot;x&quot; &#39;y&#x27;&apos; &eacute; &#36;1 &unknown; &#1114112; & x"));
    final CheckAlgorithm algorithm = registry.findAlgorithm(48).orElseThrow();

    // WHEN
    final String name = registry.getName(WIKI, algorithm);

    // THEN
    Assertions.assertThat(name).isEqualTo("<math> &amp; \"x\" 'y'' é $1 &unknown; &#1114112; & x");
  }

  @DisplayName("should name the algorithms with their number without short description")
  @Test
  void getNameWithoutShortDescription() {
    // GIVEN
    givenConfiguration(Map.of("error_048_prio_frwiki", "3"));
    final CheckAlgorithm algorithm = registry.findAlgorithm(48).orElseThrow();

    // WHEN
    final String name = registry.getName(WIKI, algorithm);

    // THEN
    Assertions.assertThat(name).isEqualTo("Error No. 48");
  }

  private void givenConfiguration(final Map<String, String> properties) {
    configurationRepository.setConfiguration(
        WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }
}
