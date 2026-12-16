package org.wpcleaner.lib.check.algorithm.a5xx.a51x.a515;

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
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm515Test {

  private static final int ALGORITHM = 515;
  private static final String PAGE = "Paris";
  private static final String REDIRECT = "Ville de Paris";

  @Autowired private CheckAlgorithm515 algorithm;
  @Autowired private RedirectsToPageRetriever retriever;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;
  @Autowired private MockApiLinksHere mockApiLinksHere;
  @Autowired private MockRestServiceServer mediaWikiServer;

  @BeforeEach
  void setUp() {
    mediaWikiServer.reset();
    givenPriority("3");
  }

  @DisplayName("should report nothing when the redirects to the page were not retrieved")
  @Test
  void reportNothingWithoutData() {
    // GIVEN
    final String text = "a [[Ville de Paris]] b";

    // WHEN
    final List<CheckError> errors =
        algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis(PAGE, text));

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report each link to a redirect to the page, with two replacements")
  @Test
  void reportLinksThroughRedirects() {
    // GIVEN
    final String text = "a [[Ville de Paris]] b [[Lyon]] c [[Ville de Paris|la capitale]] d";

    // WHEN
    final List<CheckError> errors = analyze(text, REDIRECT);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "[[Ville de Paris]]", "Ville de Paris"),
            error(text, "[[Ville de Paris|la capitale]]", "la capitale"));
  }

  @DisplayName(
      "should include the anchor in the displayed text, and match titles after normalization")
  @Test
  void reportAnchorAndNormalizedTitles() {
    // GIVEN
    final String text = "a [[ville_de Paris#Histoire]] b [[:Ville de Paris]]";

    // WHEN
    final List<CheckError> errors = analyze(text, REDIRECT);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, "[[ville_de Paris#Histoire]]", "ville_de Paris#Histoire"),
            error(text, "[[:Ville de Paris]]", "Ville de Paris"));
  }

  @DisplayName("should report a redirect from another namespace")
  @Test
  void reportOtherNamespace() {
    // GIVEN
    final String text = "a [[Projet:Paris]] b [[Paris]]";

    // WHEN
    final List<CheckError> errors = analyze(text, "Projet:Paris");

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, "[[Projet:Paris]]", "Projet:Paris"));
  }

  @DisplayName("should report the line of a link in an image map, deletable when alone")
  @Test
  void reportLinkInImagemap() {
    // GIVEN
    final String line = "rect 0 0 10 10 [[Ville de Paris]]";
    final String text = "<imagemap>\nImage:Carte.png|vignette\n" + line + "\n</imagemap>";

    // WHEN
    final List<CheckError> errors = analyze(text, REDIRECT);

    // THEN
    final int lineBegin = text.indexOf(line);
    Assertions.assertThat(errors)
        .containsExactly(
            new CheckError(
                ALGORITHM,
                lineBegin,
                lineBegin + line.length(),
                List.of(new Replacement("", false))));
  }

  @DisplayName("should keep reporting links after an edit of the text")
  @Test
  void reportAfterEdit() {
    // GIVEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(PAGE, "a [[Lyon]]");
    givenRedirects(REDIRECT).storeIn(analysis);
    final String text = "[[Ville de Paris]] b";

    // WHEN
    final List<CheckError> errors = algorithm.analyze(analysis.withText(text));

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, "[[Ville de Paris]]", "Ville de Paris"));
  }

  @DisplayName("should not call the API when the algorithm is not active")
  @Test
  void doNotRetrieveWhenInactive() {
    // GIVEN
    givenPriority("0");

    // WHEN
    final RedirectsToPage retrieved =
        retriever.retrieveRedirectsTo(PageAnalysisTestFactory.WIKI, PAGE);

    // THEN
    mediaWikiServer.verify();
    Assertions.assertThat(retrieved.titles()).isEmpty();
  }

  private void givenPriority(final String priority) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(Map.of("error_515_prio_frwiki", priority), Map.of(), "frwiki"));
  }

  private List<CheckError> analyze(final String text, final String... redirects) {
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(PAGE, text);
    givenRedirects(redirects).storeIn(analysis);
    return algorithm.analyze(analysis);
  }

  private RedirectsToPage givenRedirects(final String... redirects) {
    final LinksHereQuery query =
        LinksHereQuery.emptyBuilder()
            .limit(Limit.max())
            .properties(Set.of(Properties.TITLE))
            .show(Set.of(Show.REDIRECT))
            .build();
    mockApiLinksHere
        .givenRetrieveLinksHereByTitle(PageAnalysisTestFactory.WIKI, List.of(PAGE), query)
        .willReturn(List.of(page(redirects)));
    final RedirectsToPage retrieved =
        retriever.retrieveRedirectsTo(PageAnalysisTestFactory.WIKI, PAGE);
    mediaWikiServer.verify();
    mediaWikiServer.reset();
    return retrieved;
  }

  private static Page page(final String... redirects) {
    return new Page(
        List.of(redirects).stream().map(title -> new LinkHere(0, null, null, title)).toList(),
        false,
        0,
        1,
        PAGE);
  }

  private static CheckError error(final String text, final String link, final String displayed) {
    final int begin = text.indexOf(link);
    return new CheckError(
        ALGORITHM,
        begin,
        begin + link.length(),
        List.of(
            new Replacement(displayed, false), new Replacement("'''" + displayed + "'''", false)));
  }
}
