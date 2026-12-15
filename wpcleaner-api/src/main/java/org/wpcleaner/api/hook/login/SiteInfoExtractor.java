package org.wpcleaner.api.hook.login;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.query.meta.siteinfo.SiteInfo;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class SiteInfoExtractor {

  private final ExtensionTagExtractor extensionTagExtractor;
  private final InterwikiExtractor interwikiExtractor;
  private final LinkTrailExtractor linkTrailExtractor;
  private final LinterCategoryExtractor linterCategoryExtractor;
  private final MagicLinkExtractor magicLinkExtractor;
  private final MagicWordExtractor magicWordExtractor;
  private final MainPageExtractor mainPageExtractor;
  private final NamespaceExtractor namespaceExtractor;
  private final ProtocolExtractor protocolExtractor;
  private final SpecialPageExtractor specialPageExtractor;

  // One extractor per part of the site information, called in a fixed order by extract
  @SuppressWarnings("PMD.ExcessiveParameterList")
  public SiteInfoExtractor(
      final ExtensionTagExtractor extensionTagExtractor,
      final InterwikiExtractor interwikiExtractor,
      final LinkTrailExtractor linkTrailExtractor,
      final LinterCategoryExtractor linterCategoryExtractor,
      final MagicLinkExtractor magicLinkExtractor,
      final MagicWordExtractor magicWordExtractor,
      final MainPageExtractor mainPageExtractor,
      final NamespaceExtractor namespaceExtractor,
      final ProtocolExtractor protocolExtractor,
      final SpecialPageExtractor specialPageExtractor) {
    this.extensionTagExtractor = extensionTagExtractor;
    this.interwikiExtractor = interwikiExtractor;
    this.linkTrailExtractor = linkTrailExtractor;
    this.linterCategoryExtractor = linterCategoryExtractor;
    this.magicLinkExtractor = magicLinkExtractor;
    this.magicWordExtractor = magicWordExtractor;
    this.mainPageExtractor = mainPageExtractor;
    this.namespaceExtractor = namespaceExtractor;
    this.protocolExtractor = protocolExtractor;
    this.specialPageExtractor = specialPageExtractor;
  }

  public void extract(final WikiDefinition wiki, final SiteInfo siteInfo) {
    namespaceExtractor.extract(wiki, siteInfo);
    interwikiExtractor.extract(wiki, siteInfo);
    protocolExtractor.extract(wiki, siteInfo);
    extensionTagExtractor.extract(wiki, siteInfo);
    magicWordExtractor.extract(wiki, siteInfo);
    magicLinkExtractor.extract(wiki, siteInfo);
    mainPageExtractor.extract(wiki, siteInfo);
    linkTrailExtractor.extract(wiki, siteInfo);
    linterCategoryExtractor.extract(wiki, siteInfo);
    specialPageExtractor.extract(wiki, siteInfo);
  }
}
