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
import org.wpcleaner.api.repository.linktrail.LinkTrail;
import org.wpcleaner.api.repository.linktrail.LinkTrailRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;

class LinkTrailExtractorTest {

  private static final WikiDefinition WIKI = WikipediaDefinitions.EN;
  private static final String TEXT = "[[A]]bé";

  @DisplayName("Should keep letters as link trail when SiteInfo has no link trail")
  @Test
  void extractWithoutLinkTrail() {
    // GIVEN
    final LinkTrailRepository repository = new LinkTrailRepository();
    final LinkTrailExtractor extractor = new LinkTrailExtractor(repository);

    // WHEN
    extractor.extract(WIKI, SiteInfoTestFactory.createSiteInfo(Map.of(), null));

    // THEN
    Assertions.assertThat(repository.getLinkTrail(WIKI)).isEqualTo(LinkTrail.LETTERS);
  }

  @DisplayName("Should extract the link trail from SiteInfo")
  @Test
  void extractLinkTrail() {
    // GIVEN
    final LinkTrailRepository repository = new LinkTrailRepository();
    final LinkTrailExtractor extractor = new LinkTrailExtractor(repository);

    // WHEN
    extractor.extract(
        WIKI,
        SiteInfoTestFactory.createSiteInfo(
            Map.of(), SiteInfoTestFactory.createGeneralWithLinkTrail("/^([a-z]+)(.*)$/sD")));

    // THEN
    Assertions.assertThat(repository.getLinkTrail(WIKI).end(TEXT, 5)).isEqualTo(6);
  }

  @DisplayName("Should keep letters as link trail when the link trail is invalid")
  @Test
  void extractInvalidLinkTrail() {
    // GIVEN
    final LinkTrailRepository repository = new LinkTrailRepository();
    final LinkTrailExtractor extractor = new LinkTrailExtractor(repository);

    // WHEN
    extractor.extract(
        WIKI,
        SiteInfoTestFactory.createSiteInfo(
            Map.of(), SiteInfoTestFactory.createGeneralWithLinkTrail("/^([a-z+)(.*)$/sD")));

    // THEN
    Assertions.assertThat(repository.getLinkTrail(WIKI)).isEqualTo(LinkTrail.LETTERS);
  }
}
