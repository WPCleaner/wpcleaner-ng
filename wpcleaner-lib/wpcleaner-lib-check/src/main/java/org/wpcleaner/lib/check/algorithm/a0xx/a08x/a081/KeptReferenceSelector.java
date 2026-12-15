package org.wpcleaner.lib.check.algorithm.a0xx.a08x.a081;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import org.wpcleaner.lib.check.algorithm.reference.Reference;
import org.wpcleaner.lib.check.algorithm.reference.ReferenceLocation;

final class KeptReferenceSelector {

  private static final List<String> AUTOMATIC_NAME_PREFIXES = List.of(":", "ref_auto_");
  private static final String DIGITS = "0123456789";

  private KeptReferenceSelector() {}

  static Optional<Reference> select(final List<Reference> references) {
    final List<Reference> named =
        references.stream().filter(reference -> reference.name() != null).toList();
    if (named.isEmpty()) {
      return Optional.empty();
    }
    final Optional<Reference> inReferencesTag = findFirst(named, ReferenceLocation.REFERENCES_TAG);
    if (inReferencesTag.isPresent()) {
      return inReferencesTag;
    }
    final Optional<Reference> inReferencesTemplate =
        findFirst(named, ReferenceLocation.REFERENCES_TEMPLATE);
    if (inReferencesTemplate.isPresent()) {
      return inReferencesTemplate;
    }
    final List<Reference> outsideTemplates =
        preferMatching(named, reference -> reference.location() != ReferenceLocation.TEMPLATE);
    final List<Reference> realNames =
        preferMatching(outsideTemplates, reference -> hasRealName(name(reference)));
    final List<Reference> lowerNames =
        preferMatching(realNames, reference -> hasNoLowerName(name(reference), realNames));
    return Optional.of(lowerNames.getFirst());
  }

  static String selectName(final List<Reference> references, final Reference kept) {
    final List<Reference> named =
        references.stream().filter(reference -> reference.name() != null).toList();
    final List<Reference> realNames =
        preferMatching(named, reference -> hasRealName(name(reference)));
    final List<Reference> lowerNames =
        preferMatching(realNames, reference -> hasNoLowerName(name(reference), realNames));
    final String keptName = name(kept);
    if (lowerNames.stream().anyMatch(reference -> keptName.equals(name(reference)))) {
      return keptName;
    }
    return name(
        preferMatching(lowerNames, reference -> reference.location() != ReferenceLocation.TEMPLATE)
            .getFirst());
  }

  private static Optional<Reference> findFirst(
      final List<Reference> references, final ReferenceLocation location) {
    return references.stream().filter(reference -> reference.location() == location).findFirst();
  }

  private static List<Reference> preferMatching(
      final List<Reference> references, final Predicate<Reference> predicate) {
    final List<Reference> matching = references.stream().filter(predicate).toList();
    return matching.isEmpty() ? references : matching;
  }

  private static String name(final Reference reference) {
    return Objects.requireNonNullElse(reference.name(), "");
  }

  private static boolean hasRealName(final String name) {
    return AUTOMATIC_NAME_PREFIXES.stream()
        .noneMatch(prefix -> name.startsWith(prefix) && isDigits(name.substring(prefix.length())));
  }

  private static boolean hasNoLowerName(final String name, final List<Reference> references) {
    return references.stream()
        .map(KeptReferenceSelector::name)
        .filter(otherName -> !name.equals(otherName))
        .noneMatch(otherName -> isLowerName(name, otherName));
  }

  private static boolean isLowerName(final String name, final String otherName) {
    return name.length() > otherName.length()
        && name.startsWith(otherName)
        && isDigits(name.substring(otherName.length()));
  }

  private static boolean isDigits(final String text) {
    return text.chars().allMatch(character -> DIGITS.indexOf(character) >= 0);
  }
}
