package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.client.MockRestServiceServer;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.prop.linkshere.LinkHere;
import org.wpcleaner.api.api.query.prop.linkshere.LinksHereParameters.Properties;
import org.wpcleaner.api.api.query.prop.linkshere.LinksHereParameters.Show;
import org.wpcleaner.api.api.query.prop.linkshere.LinksHereQuery;
import org.wpcleaner.api.api.query.prop.linkshere.MockApiLinksHere;
import org.wpcleaner.api.api.query.prop.linkshere.Page;
import org.wpcleaner.lib.check.algorithm.a5xx.a50x.a508.MissingTemplates;
import org.wpcleaner.lib.check.algorithm.a5xx.a51x.a515.RedirectsToPage;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class PageDataRetrieversTest {

  private static final String PAGE = "Paris";

  @Autowired private List<PageDataRetriever> retrievers;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private MockApiLinksHere mockApiLinksHere;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @BeforeEach
  void setUp() {
    mediaWikiServer.reset();
  }

  @DisplayName("should store in the analysis the data of every retriever")
  @Test
  void storeDataOfEveryRetriever() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
            Map.of("error_508_prio_frwiki", "0", "error_515_prio_frwiki", "3"),
            Map.of(),
            "frwiki"));
    final LinksHereQuery query =
        LinksHereQuery.emptyBuilder()
            .limit(Limit.max())
            .properties(Set.of(Properties.TITLE))
            .show(Set.of(Show.REDIRECT))
            .build();
    mockApiLinksHere
        .givenRetrieveLinksHereByTitle(PageAnalysisTestFactory.WIKI, List.of(PAGE), query)
        .willReturn(
            List.of(
                new Page(
                    List.of(new LinkHere(0, null, null, "Ville de Paris")), false, 0, 1, PAGE)));
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(PAGE, "text");

    // WHEN
    retrievers.stream()
        .map(retriever -> retriever.retrieve(PageAnalysisTestFactory.WIKI, PAGE))
        .forEach(data -> data.storeIn(analysis));

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(retrievers).hasSize(2);
    Assertions.assertThat(RedirectsToPage.of(analysis).titles()).hasSize(1);
    Assertions.assertThat(MissingTemplates.of(analysis).titles()).isEmpty();
  }
}
