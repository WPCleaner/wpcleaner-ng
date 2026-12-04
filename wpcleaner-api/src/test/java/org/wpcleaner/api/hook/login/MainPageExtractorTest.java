package org.wpcleaner.api.hook.login;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Map;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.wpcleaner.api.api.query.meta.siteinfo.SiteInfoTestFactory;
import org.wpcleaner.api.repository.mainpage.MainPageRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;

class MainPageExtractorTest {

  private static final WikiDefinition WIKI = WikipediaDefinitions.FR;

  @DisplayName("Should extract no main page when SiteInfo has no general information")
  @Test
  void extractWithoutGeneral() {
    // GIVEN
    final MainPageRepository repository = new MainPageRepository();
    final MainPageExtractor extractor = new MainPageExtractor(repository);

    // WHEN
    extractor.extract(WIKI, SiteInfoTestFactory.createSiteInfo(Map.of(), null));

    // THEN
    Assertions.assertThat(repository.getMainPage(WIKI)).isEmpty();
  }

  @DisplayName("Should extract the main page from SiteInfo")
  @Test
  void extractMainPage() {
    // GIVEN
    final MainPageRepository repository = new MainPageRepository();
    final MainPageExtractor extractor = new MainPageExtractor(repository);

    // WHEN
    extractor.extract(
        WIKI,
        SiteInfoTestFactory.createSiteInfo(
            Map.of(), SiteInfoTestFactory.createGeneral("Wikipédia:Accueil principal")));

    // THEN
    Assertions.assertThat(repository.getMainPage(WIKI)).contains("Wikipédia:Accueil principal");
  }

  @DisplayName("Should ignore a blank main page")
  @Test
  void extractBlankMainPage() {
    // GIVEN
    final MainPageRepository repository = new MainPageRepository();
    final MainPageExtractor extractor = new MainPageExtractor(repository);

    // WHEN
    extractor.extract(
        WIKI, SiteInfoTestFactory.createSiteInfo(Map.of(), SiteInfoTestFactory.createGeneral(" ")));

    // THEN
    Assertions.assertThat(repository.getMainPage(WIKI)).isEmpty();
  }
}
