package org.wpcleaner.lib.check.algorithm.link;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.repository.linktrail.LinkTrail;

public record BracketedArticleLink(
    String target,
    ArticleUrl url,
    @Nullable String displayedText,
    int begin,
    int end,
    LinkTrail linkTrail) {

  private static final char PIPE = '|';
  private static final char OPEN = '[';
  private static final char CLOSE = ']';
  private static final char SLASH = '/';

  public static Optional<BracketedArticleLink> of(
      final PageAnalysis analysis, final ExternalLinkElement link) {
    return of(analysis, link, url -> ArticleUrl.of(analysis.getWiki(), url));
  }

  public static Optional<BracketedArticleLink> of(
      final PageAnalysis analysis, final ExternalLinkElement link, final Interwiki interwiki) {
    return of(analysis, link, url -> ArticleUrl.of(interwiki, url));
  }

  private static Optional<BracketedArticleLink> of(
      final PageAnalysis analysis,
      final ExternalLinkElement link,
      final Function<String, Optional<ArticleUrl>> parser) {
    final String text = analysis.getText();
    final int pipe = link.target().indexOf(PIPE);
    final String url = pipe < 0 ? link.target() : link.target().substring(0, pipe);
    final int contentEnd = text.charAt(link.end() - 1) == CLOSE ? link.end() - 1 : link.end();
    final String content = text.substring(link.begin() + 1, contentEnd);
    final String displayedText =
        pipe < 0 ? link.text() : content.substring(content.indexOf(PIPE) + 1);
    final int begin =
        link.begin() > 0 && text.charAt(link.begin() - 1) == OPEN ? link.begin() - 1 : link.begin();
    final int end =
        link.end() < text.length() && text.charAt(link.end()) == CLOSE
            ? link.end() + 1
            : link.end();
    return parser
        .apply(url)
        .filter(articleUrl -> articleUrl.attributes().isEmpty())
        .map(
            articleUrl ->
                new BracketedArticleLink(
                    url, articleUrl, displayedText, begin, end, analysis.getLinkTrail()));
  }

  public String internalLink() {
    return InternalLinkBuilder.to(url.title())
        .withAnchor(url.fragment())
        .withColon(url.title().charAt(0) == SLASH)
        .withLinkTrail(linkTrail)
        .withText(displayedText == null || displayedText.isEmpty() ? null : displayedText)
        .build();
  }
}
