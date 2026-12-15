package org.wpcleaner.lib.check;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.internallink.InternalLinkBuilder;
import org.wpcleaner.api.repository.linktrail.LinkTrail;

public record LanguageLinkCheck(
    String label, String host, String distantTitle, String localTitle, List<String> texts)
    implements Suggestion {

  public LanguageLinkCheck {
    texts = List.copyOf(texts);
  }

  public List<String> replacements(
      @Nullable final String languageLink, final boolean localExists, final LinkTrail linkTrail) {
    return Stream.of(
            Optional.ofNullable(languageLink), Optional.of(localTitle).filter(_ -> localExists))
        .flatMap(Optional::stream)
        .flatMap(target -> links(target, linkTrail))
        .distinct()
        .toList();
  }

  private Stream<String> links(final String target, final LinkTrail linkTrail) {
    return Stream.concat(
        texts.stream()
            .map(
                text ->
                    InternalLinkBuilder.to(target).withLinkTrail(linkTrail).withText(text).build()),
        Stream.of(InternalLinkBuilder.to(target).build()));
  }
}
