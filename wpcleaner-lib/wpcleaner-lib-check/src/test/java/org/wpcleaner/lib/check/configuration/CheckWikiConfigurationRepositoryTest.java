package org.wpcleaner.lib.check.configuration;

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
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;
import org.wpcleaner.lib.check.CheckSpringBootTest;

@CheckSpringBootTest
class CheckWikiConfigurationRepositoryTest {

  private static final WikiDefinition WIKI = WikipediaDefinitions.FR;
  private static final int CONFIGURED_ALGORITHM = 48;
  private static final int UNCONFIGURED_ALGORITHM = 49;

  @Autowired private CheckWikiConfigurationRepository repository;

  @BeforeEach
  void setUp() {
    repository.logout(new ConnectedUser(false, WIKI, "", false, List.of(), List.of()));
  }

  @DisplayName("should return the configuration of a configured algorithm")
  @Test
  void getAlgorithmConfigurationOfConfiguredAlgorithm() {
    // GIVEN
    final CheckAlgorithmConfiguration configured =
        new CheckAlgorithmConfiguration(CONFIGURED_ALGORITHM, Map.of("prio", "3"));
    repository.setConfiguration(
        WIKI, new CheckWikiConfiguration(Map.of(CONFIGURED_ALGORITHM, configured)));

    // WHEN
    final CheckAlgorithmConfiguration configuration =
        repository.getAlgorithmConfiguration(WIKI, CONFIGURED_ALGORITHM);

    // THEN
    Assertions.assertThat(configuration).isEqualTo(configured);
  }

  @DisplayName("should return an empty configuration for an unconfigured algorithm")
  @Test
  void getAlgorithmConfigurationOfUnconfiguredAlgorithm() {
    // GIVEN
    repository.setConfiguration(
        WIKI,
        new CheckWikiConfiguration(
            Map.of(
                CONFIGURED_ALGORITHM,
                new CheckAlgorithmConfiguration(CONFIGURED_ALGORITHM, Map.of("prio", "3")))));

    // WHEN
    final CheckAlgorithmConfiguration configuration =
        repository.getAlgorithmConfiguration(WIKI, UNCONFIGURED_ALGORITHM);

    // THEN
    Assertions.assertThat(configuration.number()).isEqualTo(UNCONFIGURED_ALGORITHM);
    Assertions.assertThat(configuration.properties()).isEmpty();
    Assertions.assertThat(configuration.isActive()).isFalse();
  }

  @DisplayName("should return an empty configuration for a wiki without configuration")
  @Test
  void getAlgorithmConfigurationWithoutWikiConfiguration() {
    // WHEN
    final CheckAlgorithmConfiguration configuration =
        repository.getAlgorithmConfiguration(WIKI, CONFIGURED_ALGORITHM);

    // THEN
    Assertions.assertThat(configuration.number()).isEqualTo(CONFIGURED_ALGORITHM);
    Assertions.assertThat(configuration.properties()).isEmpty();
  }
}
