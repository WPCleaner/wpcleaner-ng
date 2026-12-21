package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a529;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.magiclink.MagicLinkElement;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierInterwiki;
import org.wpcleaner.lib.check.algorithm.identifier.SuggestedIdentifierTemplate;

record IsbnReplacements(
    List<SuggestedIdentifierTemplate> templates,
    List<IdentifierInterwiki> interwikis,
    List<AutomaticReplacement> automaticReplacements) {
  Optional<CheckError> findAutomatic(
      final int algorithm, final String text, final MagicLinkElement isbn) {
    for (final AutomaticReplacement automatic : automaticReplacements) {
      final List<Replacement> replacements =
          templates.stream()
              .filter(template -> template.name().equals(automatic.templateName()))
              .map(template -> new Replacement(template.build(isbn.number()), true))
              .toList();
      final Optional<AutomaticReplacement.ReplacedArea> area =
          replacements.isEmpty() ? Optional.empty() : automatic.findArea(text, isbn);
      if (area.isPresent()) {
        return Optional.of(
            new CheckError(algorithm, area.get().begin(), area.get().end(), replacements));
      }
    }
    return Optional.empty();
  }

  CheckError suggest(final int algorithm, final SurroundedIsbn surroundedIsbn) {
    final String number = surroundedIsbn.isbn().number();
    final List<String> suggestions = new ArrayList<>();
    templates.forEach(template -> suggestions.add(template.build(number)));
    interwikis.forEach(interwiki -> suggestions.add(interwiki.build(number)));
    final List<Replacement> replacements = new ArrayList<>();
    for (final String suggestion : suggestions) {
      replacements.add(new Replacement(suggestion, false));
      if (surroundedIsbn.hasSurroundings()) {
        replacements.add(new Replacement(surroundedIsbn.surround(suggestion), false));
      }
    }
    return new CheckError(algorithm, surroundedIsbn.begin(), surroundedIsbn.end(), replacements);
  }
}
