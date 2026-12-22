package org.wpcleaner.api.repository.cache;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.wpcleaner.api.analysis.magiclink.MagicLinkPattern;
import org.wpcleaner.api.api.ConnectedUser;
import org.wpcleaner.api.repository.configuration.WPCleanerConfiguration;
import org.wpcleaner.api.repository.configuration.WPCleanerConfigurationRepository;
import org.wpcleaner.api.repository.protocol.Protocol;
import org.wpcleaner.api.repository.protocol.ProtocolRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;

class WikiCacheRepositoryTest {

  private static final WikiDefinition WIKI = WikipediaDefinitions.FR;
  private static final WikiDefinition OTHER_WIKI = WikipediaDefinitions.EN;

  @DisplayName("Should compute a cached value once for each wiki")
  @Test
  void getCached() {
    // GIVEN
    final WikiCacheRepository repository = new WikiCacheRepository();
    final AtomicInteger computations = new AtomicInteger();
    final WikiCacheKey<String> key =
        new WikiCacheKey<>(wiki -> wiki.code() + computations.incrementAndGet());

    // WHEN
    final String first = repository.getCached(WIKI, key);
    final String second = repository.getCached(WIKI, key);
    final String other = repository.getCached(OTHER_WIKI, key);

    // THEN
    Assertions.assertThat(first).isEqualTo("fr1").isSameAs(second);
    Assertions.assertThat(other).isEqualTo("en2");
  }

  @DisplayName("Should compute the cached values of a wiki again when its configuration is set")
  @Test
  void clearOnConfiguration() {
    // GIVEN
    final WikiCacheRepository repository = new WikiCacheRepository();
    final WPCleanerConfigurationRepository configurationRepository =
        new WPCleanerConfigurationRepository(repository);
    final AtomicInteger computations = new AtomicInteger();
    final WikiCacheKey<Integer> key = new WikiCacheKey<>(_ -> computations.incrementAndGet());
    repository.getCached(WIKI, key);
    repository.getCached(OTHER_WIKI, key);

    // WHEN
    configurationRepository.setConfiguration(WIKI, WPCleanerConfiguration.EMPTY);

    // THEN
    Assertions.assertThat(repository.getCached(WIKI, key)).isEqualTo(3);
    Assertions.assertThat(repository.getCached(OTHER_WIKI, key)).isEqualTo(2);
  }

  @DisplayName("Should compute the magic link pattern again when a protocol is added")
  @Test
  void clearOnProtocol() {
    // GIVEN
    final ProtocolRepository protocolRepository = new ProtocolRepository(new WikiCacheRepository());
    protocolRepository.addProtocol(WIKI, new Protocol("https://"));
    final MagicLinkPattern before = protocolRepository.getMagicLinkPattern(WIKI);

    // WHEN
    protocolRepository.addProtocol(WIKI, new Protocol("ftp://"));

    // THEN
    Assertions.assertThat(before.protocols())
        .extracting(Protocol::value)
        .containsExactly("https://");
    Assertions.assertThat(protocolRepository.getMagicLinkPattern(WIKI).protocols())
        .extracting(Protocol::value)
        .containsExactlyInAnyOrder("https://", "ftp://");
  }

  @DisplayName("Should compute every cached value again after a logout")
  @Test
  void clearOnLogout() {
    // GIVEN
    final WikiCacheRepository repository = new WikiCacheRepository();
    final AtomicInteger computations = new AtomicInteger();
    final WikiCacheKey<Integer> key = new WikiCacheKey<>(_ -> computations.incrementAndGet());
    repository.getCached(WIKI, key);
    repository.getCached(OTHER_WIKI, key);

    // WHEN
    repository.logout(new ConnectedUser(false, WIKI, "", false, List.of(), List.of()));

    // THEN
    Assertions.assertThat(repository.getCached(WIKI, key)).isEqualTo(3);
    Assertions.assertThat(repository.getCached(OTHER_WIKI, key)).isEqualTo(4);
  }
}
