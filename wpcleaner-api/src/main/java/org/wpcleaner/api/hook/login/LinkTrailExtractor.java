package org.wpcleaner.api.hook.login;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.api.query.meta.siteinfo.General;
import org.wpcleaner.api.api.query.meta.siteinfo.SiteInfo;
import org.wpcleaner.api.repository.linktrail.LinkTrail;
import org.wpcleaner.api.repository.linktrail.LinkTrailRepository;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

@Service
public class LinkTrailExtractor {

  private final LinkTrailRepository repository;

  public LinkTrailExtractor(final LinkTrailRepository repository) {
    this.repository = repository;
  }

  public void extract(final WikiDefinition wiki, final SiteInfo siteInfo) {
    Optional.ofNullable(siteInfo.general())
        .map(General::linkTrail)
        .flatMap(LinkTrail::fromPhpRegex)
        .ifPresent(linkTrail -> repository.setLinkTrail(wiki, linkTrail));
  }
}
