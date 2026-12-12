package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a106;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplate;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnElement;
import org.wpcleaner.lib.check.algorithm.identifier.issn.IssnSuggestions;

final class IssnCorrections {

  private static final String PREFIX_WITH_SPACE = IssnElement.PREFIX + " ";
  private static final String IGNORED_CHARACTERS = "-‐–.\t ";
  private static final int SEPARATOR_POSITION = IssnElement.ISSN_LENGTH / 2;
  private static final char SEPARATOR = '-';

  private final String text;
  private final boolean article;
  private final List<SuggestedIdentifierTemplate> suggestedTemplates;

  IssnCorrections(
      final PageAnalysis analysis, final List<SuggestedIdentifierTemplate> suggestedTemplates) {
    this.text = analysis.getText();
    this.article = analysis.getPageTitle().namespace() == CommonNamespaces.MAIN.id;
    this.suggestedTemplates = List.copyOf(suggestedTemplates);
  }

  List<Replacement> of(final IssnElement issn) {
    final Optional<String> cleaned = clean(issn);
    if (cleaned.isEmpty()) {
      return List.of();
    }
    final List<Replacement> corrections = new ArrayList<>();
    add(corrections, issn, cleaned.get(), article && isAutomatic(issn));
    final String substitutedValue =
        cleaned.get().replace('x', 'X').replace('O', '0').replace('I', '1').replace('B', '8');
    add(corrections, issn, substitutedValue, false);
    return List.copyOf(corrections);
  }

  private boolean isAutomatic(final IssnElement issn) {
    if (issn.isTemplateParameter()) {
      return true;
    }
    final String fullText = text.substring(issn.begin(), issn.end());
    return fullText.startsWith(IssnElement.PREFIX)
        && fullText.substring(IssnElement.PREFIX.length()).trim().equals(issn.value());
  }

  private static Optional<String> clean(final IssnElement issn) {
    String value = issn.value();
    if (value.startsWith(IssnElement.PREFIX)) {
      value = value.substring(IssnElement.PREFIX.length());
    }
    final StringBuilder cleanedValue = new StringBuilder();
    for (int index = 0; index < value.length(); index++) {
      final char character = value.charAt(index);
      if (IGNORED_CHARACTERS.indexOf(character) < 0) {
        cleanedValue.append(character);
      }
    }
    if (cleanedValue.length() != IssnElement.ISSN_LENGTH) {
      return Optional.empty();
    }
    return Optional.of(cleanedValue.insert(SEPARATOR_POSITION, SEPARATOR).toString());
  }

  private void add(
      final List<Replacement> corrections,
      final IssnElement issn,
      final String value,
      final boolean automatic) {
    if (!hasValidChecksum(value)) {
      return;
    }
    if (issn.isTemplateParameter()) {
      corrections.add(new Replacement(value, automatic));
      return;
    }
    corrections.add(new Replacement(PREFIX_WITH_SPACE + value, automatic));
    for (final SuggestedIdentifierTemplate template : suggestedTemplates) {
      corrections.add(new Replacement(template.build(value), false));
    }
  }

  private static boolean hasValidChecksum(final String value) {
    final Optional<Character> checksum =
        IssnElement.computeChecksum(IssnSuggestions.cleanNumber(value));
    return checksum.filter(character -> character == value.charAt(value.length() - 1)).isPresent();
  }
}
