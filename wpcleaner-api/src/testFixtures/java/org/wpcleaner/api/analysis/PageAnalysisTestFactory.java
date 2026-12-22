package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.jspecify.annotations.NonNull;
import org.wpcleaner.api.repository.CaseType;
import org.wpcleaner.api.repository.cache.WikiCacheRepository;
import org.wpcleaner.api.repository.extensiontag.ExtensionTag;
import org.wpcleaner.api.repository.extensiontag.ExtensionTagRepository;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.repository.interwiki.InterwikiRepository;
import org.wpcleaner.api.repository.linktrail.LinkTrail;
import org.wpcleaner.api.repository.linktrail.LinkTrailRepository;
import org.wpcleaner.api.repository.magiclink.MagicLinkRepository;
import org.wpcleaner.api.repository.magiclink.MagicLinkType;
import org.wpcleaner.api.repository.magicword.MagicWord;
import org.wpcleaner.api.repository.magicword.MagicWordRepository;
import org.wpcleaner.api.repository.mainpage.MainPageRepository;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.Namespace;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.repository.protocol.Protocol;
import org.wpcleaner.api.repository.protocol.ProtocolRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;

public final class PageAnalysisTestFactory {

  public static final WikiDefinition WIKI = WikipediaDefinitions.FR;
  public static final WikiDefinition CASE_SENSITIVE_WIKI = WikipediaDefinitions.DE;
  public static final WikiDefinition ENGLISH_WIKI = WikipediaDefinitions.EN;
  public static final String MAIN_PAGE = "Wikipédia:Accueil principal";
  private static final String DEFAULT_TITLE = "Title";
  private static final String ENGLISH_LINK_TRAIL = "/^([a-z]+)(.*)$/sD";

  private PageAnalysisTestFactory() {}

  public static PageAnalysis createPageAnalysis(final String text) {
    return createPageAnalysis(WIKI, DEFAULT_TITLE, text);
  }

  public static PageAnalysis createPageAnalysis(final String title, final String text) {
    return createPageAnalysis(WIKI, title, text);
  }

  public static PageAnalysis createPageAnalysis(final WikiDefinition wiki, final String text) {
    return createPageAnalysis(wiki, DEFAULT_TITLE, text);
  }

  public static PageAnalysis createPageAnalysis(
      final WikiDefinition wiki, final String title, final String text) {
    return createPageAnalysisFactory().analysis(wiki, title, text);
  }

  public static PageAnalysisFactory createPageAnalysisFactory() {
    return new PageAnalysisFactory(
        new PageAnalysisRepositories(
            createExtensionTagRepository(),
            createInterwikiRepository(),
            createLinkTrailRepository(),
            createMagicLingRepository(),
            createMagicWordRepository(),
            createMainPageRepository(),
            createNamespaceRepository(),
            createProtocolRepository()));
  }

  private static @NonNull LinkTrailRepository createLinkTrailRepository() {
    final LinkTrailRepository linkTrailRepository = new LinkTrailRepository();
    LinkTrail.fromPhpRegex(ENGLISH_LINK_TRAIL)
        .ifPresent(linkTrail -> linkTrailRepository.setLinkTrail(ENGLISH_WIKI, linkTrail));
    return linkTrailRepository;
  }

  private static @NonNull InterwikiRepository createInterwikiRepository() {
    final InterwikiRepository interwikiRepository =
        new InterwikiRepository(new WikiCacheRepository());
    addInterwikis(interwikiRepository);
    return interwikiRepository;
  }

  public static void addInterwikis(final InterwikiRepository interwikiRepository) {
    List.of(
            new Interwiki("aen", true, false, "https://en.wikipedia.org/wiki/$1", null, null),
            new Interwiki("de", true, false, "https://de.wikipedia.org/wiki/$1", "Deutsch", null),
            new Interwiki("den", true, false, "https://en.wikipedia.org/wiki/$1", "English", "en"),
            new Interwiki("en", true, false, "https://en.wikipedia.org/wiki/$1", "English", null),
            new Interwiki("es", true, false, "https://es.wikipedia.org/wiki/$1", "Español", null),
            new Interwiki("ex", true, false, "https://example.org/wiki/$1", null, null),
            new Interwiki("fr", true, false, "https://fr.wikipedia.org/wiki/$1", "Français", null),
            new Interwiki("google", false, false, "https://www.google.com/search?q=$1", null, null),
            new Interwiki("home", true, false, "https://example.org/", null, null),
            new Interwiki("w", true, false, "https://en.wikipedia.org/wiki/$1", null, null),
            new Interwiki("wikidata", true, false, "https://www.wikidata.org/wiki/$1", null, null),
            new Interwiki("wikt", true, false, "https://fr.wiktionary.org/wiki/$1", null, null))
        .forEach(interwiki -> interwikiRepository.addInterwiki(WIKI, interwiki));
  }

  private static @NonNull NamespaceRepository createNamespaceRepository() {
    final NamespaceRepository namespaceRepository =
        new NamespaceRepository(new WikiCacheRepository());
    namespaceRepository.addNamespace(
        WIKI,
        new Namespace(
            CommonNamespaces.CATEGORY.id,
            "Category",
            "Catégorie",
            List.of("Catégories"),
            CaseType.FIRST_LETTER));
    namespaceRepository.addNamespace(
        WIKI,
        new Namespace(
            CommonNamespaces.FILE.id, "File", "Fichier", List.of("Image"), CaseType.FIRST_LETTER));
    namespaceRepository.addNamespace(
        WIKI,
        new Namespace(
            CommonNamespaces.USER.id,
            "User",
            "Utilisateur",
            List.of("Utilisatrice"),
            CaseType.FIRST_LETTER));
    namespaceRepository.addNamespace(
        WIKI,
        new Namespace(
            CommonNamespaces.USER_TALK.id,
            "User talk",
            "Discussion utilisateur",
            List.of("Discussion utilisatrice"),
            CaseType.FIRST_LETTER));
    namespaceRepository.addNamespace(
        WIKI,
        new Namespace(
            CommonNamespaces.DRAFT.id, "Draft", "Brouillon", List.of(), CaseType.FIRST_LETTER));
    namespaceRepository.addNamespace(
        WIKI,
        new Namespace(
            CommonNamespaces.DRAFT_TALK.id,
            "Draft talk",
            "Discussion brouillon",
            List.of(),
            CaseType.FIRST_LETTER));
    namespaceRepository.addNamespace(
        WIKI,
        new Namespace(
            CommonNamespaces.SPECIAL.id, "Special", "Spécial", List.of(), CaseType.FIRST_LETTER));
    namespaceRepository.addNamespace(
        WIKI,
        new Namespace(
            CommonNamespaces.TEMPLATE.id, "Template", "Modèle", List.of(), CaseType.FIRST_LETTER));
    namespaceRepository.addNamespace(
        CASE_SENSITIVE_WIKI,
        new Namespace(
            CommonNamespaces.CATEGORY.id,
            "Category",
            "Catégorie",
            List.of(),
            CaseType.CASE_SENSITIVE));
    namespaceRepository.addNamespace(
        ENGLISH_WIKI,
        new Namespace(
            CommonNamespaces.CATEGORY.id,
            "Category",
            "Category",
            List.of(),
            CaseType.FIRST_LETTER));
    return namespaceRepository;
  }

  private static @NonNull ProtocolRepository createProtocolRepository() {
    final ProtocolRepository protocolRepository = new ProtocolRepository(new WikiCacheRepository());
    Stream.of(WIKI, ENGLISH_WIKI)
        .forEach(
            wiki ->
                Stream.of("https://", "http://", "//")
                    .forEach(
                        protocol -> protocolRepository.addProtocol(wiki, new Protocol(protocol))));
    return protocolRepository;
  }

  private static @NonNull ExtensionTagRepository createExtensionTagRepository() {
    final ExtensionTagRepository extensionTagRepository = new ExtensionTagRepository();
    Stream.of(
            "nowiki",
            "pre",
            "ref",
            "references",
            "math",
            "ce",
            "chem",
            "score",
            "inputbox",
            "gallery",
            "hiero",
            "imagemap",
            "section",
            "mapframe",
            "source",
            "syntaxhighlight",
            "timeline")
        .forEach(name -> extensionTagRepository.addExtensionTag(WIKI, new ExtensionTag(name)));
    return extensionTagRepository;
  }

  private static @NonNull MagicLinkRepository createMagicLingRepository() {
    final MagicLinkRepository magicLinkRepository = new MagicLinkRepository();
    magicLinkRepository.enableMagicLink(WIKI, MagicLinkType.ISBN);
    magicLinkRepository.enableMagicLink(WIKI, MagicLinkType.PMID);
    magicLinkRepository.enableMagicLink(WIKI, MagicLinkType.RFC);
    return magicLinkRepository;
  }

  private static @NonNull MainPageRepository createMainPageRepository() {
    final MainPageRepository mainPageRepository = new MainPageRepository();
    mainPageRepository.setMainPage(WIKI, MAIN_PAGE);
    return mainPageRepository;
  }

  private static @NonNull MagicWordRepository createMagicWordRepository() {
    final MagicWordRepository magicWordRepository =
        new MagicWordRepository(new WikiCacheRepository());
    Stream.of(
            new MagicWord("!", List.of("!"), true, false, false, true),
            new MagicWord("=", List.of("="), true, false, false, true),
            new MagicWord("chart", List.of("chart"), false, false, true, false),
            new MagicWord("related", List.of("related"), false, false, true, false),
            new MagicWord(
                "currentyear", List.of("ANNEEACTUELLE", "CURRENTYEAR"), true, false, false, true),
            new MagicWord(
                "defaultsort", List.of("CLEFDETRI:", "DEFAULTSORT:"), true, false, true, false),
            new MagicWord(
                "displaytitle", List.of("AFFICHERTITRE", "DISPLAYTITLE"), true, false, true, false),
            new MagicWord("expr", List.of("expr"), false, false, true, false),
            new MagicWord(
                "forcetoc",
                List.of("__FORCERSOMMAIRE__", "__FORCETOC__"),
                false,
                true,
                false,
                false),
            new MagicWord(
                "formatnum", List.of("formatnombre", "formatnum"), false, false, true, false),
            new MagicWord("if", List.of("si", "if"), false, false, true, false),
            new MagicWord("ifexpr", List.of("siexpr", "ifexpr"), false, false, true, false),
            new MagicWord("index", List.of("__INDEX__"), false, true, false, false),
            new MagicWord("invoke", List.of("invoke"), false, false, true, false),
            new MagicWord("noindex", List.of("__NOINDEX__"), false, true, false, false),
            new MagicWord(
                "nonewsectionlink", List.of("__NONEWSECTIONLINK__"), false, true, false, false),
            new MagicWord("tag", List.of("tag"), false, false, true, false),
            new MagicWord("time", List.of("time"), false, false, true, false),
            new MagicWord("img_alt", List.of("alt=$1"), true, false, false, false),
            new MagicWord("img_link", List.of("lien=$1", "link=$1"), true, false, false, false),
            new MagicWord("img_page", List.of("page=$1", "page $1"), true, false, false, false),
            new MagicWord("img_right", List.of("droite", "right"), true, false, false, false),
            new MagicWord(
                "img_thumbnail",
                List.of("vignette", "thumb", "thumbnail"),
                true,
                false,
                false,
                false),
            new MagicWord(
                "img_upright",
                List.of("redresse", "redresse=$1", "upright", "upright=$1"),
                true,
                false,
                false,
                false),
            new MagicWord("img_width", List.of("$1px"), true, false, false, false),
            new MagicWord("img_left", List.of("gauche", "left"), true, false, false, false),
            new MagicWord("img_center", List.of("centre", "center"), true, false, false, false),
            new MagicWord("img_none", List.of("aucun", "none"), true, false, false, false),
            new MagicWord("img_border", List.of("bordure", "border"), true, false, false, false),
            new MagicWord(
                "img_framed", List.of("cadre", "frame", "framed"), true, false, false, false),
            new MagicWord(
                "img_frameless", List.of("sans_cadre", "frameless"), true, false, false, false),
            new MagicWord(
                "img_manualthumb", List.of("thumb=$1", "thumbnail=$1"), true, false, false, false),
            new MagicWord("img_class", List.of("class=$1"), true, false, false, false),
            new MagicWord("img_top", List.of("top"), true, false, false, false),
            new MagicWord("img_middle", List.of("middle"), true, false, false, false),
            new MagicWord("img_bottom", List.of("bottom"), true, false, false, false),
            new MagicWord("img_sub", List.of("sub"), true, false, false, false),
            new MagicWord(
                "timedmedia_thumbtime", List.of("thumbtime=$1"), true, false, false, false),
            new MagicWord("timedmedia_starttime", List.of("start=$1"), true, false, false, false),
            new MagicWord("language", List.of("#LANGUE", "#LANGUAGE"), false, false, true, false),
            new MagicWord(
                "notoc", List.of("__AUCUNSOMMAIRE__", "__NOTOC__"), false, true, false, false),
            new MagicWord("toc", List.of("__SOMMAIRE__", "__TOC__"), false, true, false, false),
            new MagicWord("msg", List.of("MSG:"), false, false, false, false),
            new MagicWord("msgnw", List.of("MSGNW:"), false, false, false, false),
            new MagicWord("raw", List.of("RAW:"), false, false, false, false),
            new MagicWord("safesubst", List.of("SAFESUBST:"), false, false, false, false),
            new MagicWord("subst", List.of("SUBST:"), false, false, false, false),
            new MagicWord("lc", List.of("MINUS:", "LC:"), false, false, true, false),
            new MagicWord("lst", List.of("lst", "section"), false, false, true, false),
            new MagicWord("pagename", List.of("NOMPAGE", "PAGENAME"), true, false, true, true),
            new MagicWord(
                "redirect", List.of("#REDIRECTION", "#REDIRECT"), false, false, false, false))
        .forEach(magicWord -> magicWordRepository.addMagicWord(WIKI, magicWord));
    Stream.of(WikipediaDefinitions.EL, WikipediaDefinitions.ES, WikipediaDefinitions.SV)
        .forEach(
            wiki ->
                magicWordRepository.addMagicWord(
                    wiki,
                    new MagicWord(
                        "defaultsort", List.of("DEFAULTSORT:"), true, false, true, false)));
    return magicWordRepository;
  }
}
