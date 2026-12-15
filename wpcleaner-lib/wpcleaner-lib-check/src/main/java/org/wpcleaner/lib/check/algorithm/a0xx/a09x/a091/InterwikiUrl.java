package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a091;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.repository.linktrail.LinkTrail;
import org.wpcleaner.lib.check.algorithm.link.ArticleUrl;

record InterwikiUrl(Interwiki interwiki, ArticleUrl url) {

  String internalLink(final String displayedText, final LinkTrail linkTrail) {
    return InternalLinkBuilder.to(interwiki.prefix() + ":" + url.title())
        .withAnchor(url.fragment())
        .withColon(true)
        .withLinkTrail(linkTrail)
        .withText(displayedText)
        .build();
  }
}
