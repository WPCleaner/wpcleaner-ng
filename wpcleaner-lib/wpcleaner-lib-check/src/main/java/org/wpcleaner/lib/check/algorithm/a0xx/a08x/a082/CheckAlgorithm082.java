package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a082;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.link.ArticleUrl;

@Component
public class CheckAlgorithm082 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 82;
  private static final String TITLE_PARAMETER = "$1";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    if (analysis.getPageTitle().namespace() != CommonNamespaces.MAIN.id) {
      return List.of();
    }
    return analysis.getInterwikiLinks().stream()
        .flatMap(
            link ->
                Interwiki.findInterwiki(analysis.getInterwikis(), link.prefix())
                    .filter(interwiki -> interwiki.language() == null)
                    .map(interwiki -> createError(link, interwiki))
                    .stream())
        .toList();
  }

  private static CheckError createError(
      final InterwikiLinkElement link, final Interwiki interwiki) {
    final String text = link.text();
    final String replacement = text != null && !text.isBlank() ? text : link.target();
    final String url =
        ArticleUrl.toViewedUrl(
            interwiki.url().replace(TITLE_PARAMETER, link.target().replace(' ', '_')));
    final List<Suggestion> suggestions =
        Stream.<Suggestion>concat(
                Stream.of(replacement)
                    .filter(value -> !value.isBlank())
                    .map(value -> new Replacement(value, false)),
                Stream.of(new ExternalView(GT._T("External Viewer"), url)))
            .toList();
    return new CheckError(ALGORITHM_NUMBER, link.begin(), link.end(), suggestions);
  }
}
