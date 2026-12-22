package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.api.analysis.languagelink.LanguageLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.extensiontag.ExtensionTagRepository;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.repository.interwiki.InterwikiRepository;
import org.wpcleaner.api.repository.linktrail.LinkTrailRepository;
import org.wpcleaner.api.repository.magiclink.MagicLinkRepository;
import org.wpcleaner.api.repository.magicword.MagicWordRepository;
import org.wpcleaner.api.repository.mainpage.MainPageRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.repository.protocol.ProtocolRepository;

class PageAnalysisLanguageLinkTest {

  private static final String MAIN_PAGE = "Accueil principal";

  @DisplayName("should analyze language link when interwiki has language attribute")
  @Test
  void analyzeLanguageLink() {
    // GIVEN
    final String text = "[[en:Hello]]";
    final NamespaceRepository namespaceRepository =
        new NamespaceRepository(new WikiCacheRepository());
    final InterwikiRepository interwikiRepository =
        new InterwikiRepository(new WikiCacheRepository());
    interwikiRepository.addInterwiki(
        PageAnalysisTestFactory.WIKI,
        new Interwiki("en", true, false, "https://en.wikipedia.org/wiki/", "English", null));
    interwikiRepository.addInterwiki(
        PageAnalysisTestFactory.WIKI,
        new Interwiki("fr", true, false, "https://fr.wikipedia.org/wiki/", null, null));

    // WHEN
    final PageAnalysis analysis =
        new PageAnalysis(
            PageAnalysisTestFactory.WIKI,
            "Title",
            text,
            new PageAnalysisRepositories(
                new ExtensionTagRepository(),
                interwikiRepository,
                new LinkTrailRepository(),
                new MagicLinkRepository(),
                new MagicWordRepository(new WikiCacheRepository()),
                new MainPageRepository(),
                namespaceRepository,
                new ProtocolRepository(new WikiCacheRepository())));

    // THEN
    Assertions.assertThat(analysis.getLanguageLinks()).hasSize(1);
    Assertions.assertThat(analysis.getLanguageLinks().getFirst().begin()).isZero();
    Assertions.assertThat(analysis.getLanguageLinks().getFirst().end()).isEqualTo(text.length());
    Assertions.assertThat(analysis.getInternalLinks()).isEmpty();
  }

  @DisplayName("should analyze language link parts")
  @Test
  void analyzeLanguageLinkParts() {
    // GIVEN
    final String text = "[[en:Hello world]]";
    final InterwikiRepository interwikiRepository =
        new InterwikiRepository(new WikiCacheRepository());
    interwikiRepository.addInterwiki(
        PageAnalysisTestFactory.WIKI,
        new Interwiki("en", true, false, "https://en.wikipedia.org/wiki/", "English", null));

    // WHEN
    final PageAnalysis analysis =
        new PageAnalysis(
            PageAnalysisTestFactory.WIKI,
            "Title",
            text,
            new PageAnalysisRepositories(
                new ExtensionTagRepository(),
                interwikiRepository,
                new LinkTrailRepository(),
                new MagicLinkRepository(),
                new MagicWordRepository(new WikiCacheRepository()),
                new MainPageRepository(),
                new NamespaceRepository(new WikiCacheRepository()),
                new ProtocolRepository(new WikiCacheRepository())));

    // THEN
    Assertions.assertThat(analysis.getLanguageLinks())
        .containsExactly(new LanguageLinkElement(0, text.length(), "en", "Hello world", null));
  }

  @DisplayName("should analyze language link when prefix is surrounded by whitespace")
  @Test
  void analyzeLanguageLinkWithWhitespaceAroundPrefix() {
    // GIVEN
    final String text = "[[ en :X]]";
    final InterwikiRepository interwikiRepository =
        new InterwikiRepository(new WikiCacheRepository());
    interwikiRepository.addInterwiki(
        PageAnalysisTestFactory.WIKI,
        new Interwiki("en", true, false, "https://en.wikipedia.org/wiki/", "English", null));

    // WHEN
    final PageAnalysis analysis =
        new PageAnalysis(
            PageAnalysisTestFactory.WIKI,
            "Title",
            text,
            new PageAnalysisRepositories(
                new ExtensionTagRepository(),
                interwikiRepository,
                new LinkTrailRepository(),
                new MagicLinkRepository(),
                new MagicWordRepository(new WikiCacheRepository()),
                new MainPageRepository(),
                new NamespaceRepository(new WikiCacheRepository()),
                new ProtocolRepository(new WikiCacheRepository())));

    // THEN
    Assertions.assertThat(analysis.getInternalLinks()).isEmpty();
    Assertions.assertThat(analysis.getLanguageLinks())
        .containsExactly(new LanguageLinkElement(0, text.length(), "en", "X", null));
  }

  @DisplayName("should analyze language link whatever the case of its prefix")
  @Test
  void analyzeLanguageLinkWithPrefixInUpperCase() {
    // GIVEN
    final String text = "[[DE:Hallo]] [[De:Welt]]";

    // WHEN
    final PageAnalysis analysis = PageAnalysisTestFactory.createPageAnalysis(text);

    // THEN
    Assertions.assertThat(analysis.getInternalLinks()).isEmpty();
    Assertions.assertThat(analysis.getLanguageLinks())
        .containsExactly(
            new LanguageLinkElement(0, 12, "de", "Hallo", null),
            new LanguageLinkElement(13, 24, "de", "Welt", null));
  }

  @DisplayName("should analyze link with a local interwiki prefix as an internal link")
  @Test
  void analyzeLocalInterwikiLinkAsInternalLink() {
    // GIVEN
    final String text = "[[fr:La Mascotte|opérette]]";

    // WHEN
    final PageAnalysis analysis = createPageAnalysisWithLocalInterwiki(text);

    // THEN
    Assertions.assertThat(analysis.getLanguageLinks()).isEmpty();
    Assertions.assertThat(analysis.getInterwikiLinks()).isEmpty();
    Assertions.assertThat(analysis.getInternalLinks())
        .containsExactly(
            new InternalLinkElement(
                0,
                text.length(),
                "fr:La Mascotte",
                new PageTitle(0, "La Mascotte"),
                null,
                "opérette",
                false));
  }

  @DisplayName("should analyze language prefix after a local interwiki prefix as an interwiki link")
  @Test
  void analyzeLanguagePrefixAfterLocalInterwikiAsInterwikiLink() {
    // GIVEN
    final String text = "[[FR:en:Hello]]";

    // WHEN
    final PageAnalysis analysis = createPageAnalysisWithLocalInterwiki(text);

    // THEN
    Assertions.assertThat(analysis.getLanguageLinks()).isEmpty();
    Assertions.assertThat(analysis.getInternalLinks()).isEmpty();
    Assertions.assertThat(analysis.getInterwikiLinks())
        .containsExactly(
            new InterwikiLinkElement(0, text.length(), "en", "Hello", null, null, false));
  }

  @DisplayName("should analyze a local interwiki prefix without title as a link to the main page")
  @Test
  void analyzeLocalInterwikiWithoutTitleAsMainPageLink() {
    // GIVEN
    final String text = "[[:fr:|fr]] [[fr:|fr]]";

    // WHEN
    final PageAnalysis analysis = createPageAnalysisWithLocalInterwiki(text);

    // THEN
    Assertions.assertThat(analysis.getLanguageLinks()).isEmpty();
    Assertions.assertThat(analysis.getInterwikiLinks()).isEmpty();
    Assertions.assertThat(analysis.getInternalLinks())
        .containsExactly(
            new InternalLinkElement(0, 11, "fr:", new PageTitle(0, MAIN_PAGE), null, "fr", true),
            new InternalLinkElement(
                12, text.length(), "fr:", new PageTitle(0, MAIN_PAGE), null, "fr", false));
  }

  private static PageAnalysis createPageAnalysisWithLocalInterwiki(final String text) {
    final InterwikiRepository interwikiRepository =
        new InterwikiRepository(new WikiCacheRepository());
    interwikiRepository.addInterwiki(
        PageAnalysisTestFactory.WIKI,
        new Interwiki("en", true, false, "https://en.wikipedia.org/wiki/", "English", null));
    interwikiRepository.addInterwiki(
        PageAnalysisTestFactory.WIKI,
        new Interwiki("fr", true, true, "https://fr.wikipedia.org/wiki/", "Français", null));
    final MainPageRepository mainPageRepository = new MainPageRepository();
    mainPageRepository.setMainPage(PageAnalysisTestFactory.WIKI, MAIN_PAGE);
    return new PageAnalysis(
        PageAnalysisTestFactory.WIKI,
        "Title",
        text,
        new PageAnalysisRepositories(
            new ExtensionTagRepository(),
            interwikiRepository,
            new LinkTrailRepository(),
            new MagicLinkRepository(),
            new MagicWordRepository(new WikiCacheRepository()),
            mainPageRepository,
            new NamespaceRepository(new WikiCacheRepository()),
            new ProtocolRepository(new WikiCacheRepository())));
  }
}
