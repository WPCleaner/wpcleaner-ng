package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a509;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.repository.linktrail.LinkTrail;
import org.wpcleaner.api.repository.linktrail.LinkTrailRepository;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.GlobalFix;
import org.wpcleaner.lib.check.Replacement;

@Component
public class CheckAlgorithm509 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 509;

  private final LinkTrailRepository linkTrailRepository;

  public CheckAlgorithm509(final LinkTrailRepository linkTrailRepository) {
    this.linkTrailRepository = linkTrailRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<GlobalFix> globalFixes() {
    return List.of(GlobalFix.firstReplacements(GT._T("Compact links"), this::analyze));
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    final LinkTrail linkTrail = linkTrailRepository.getLinkTrail(analysis.getWiki());
    return analysis.getInternalLinks().stream()
        .flatMap(link -> createError(text, link, linkTrail).stream())
        .toList();
  }

  private static Optional<CheckError> createError(
      final String text, final InternalLinkElement link, final LinkTrail linkTrail) {
    if (link.text() == null || link.text().isEmpty()) {
      return Optional.empty();
    }
    final int trailEnd = linkTrail.end(text, link.end());
    if (trailEnd == link.end()) {
      return Optional.empty();
    }
    final String compacted =
        InternalLinkBuilder.from(link)
            .withLinkTrail(linkTrail)
            .withText(link.text() + text.substring(link.end(), trailEnd))
            .build();
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER, link.begin(), trailEnd, List.of(new Replacement(compacted, true))));
  }
}
