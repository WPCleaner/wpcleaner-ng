package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a527;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.lib.check.algorithm.reference.Reference;
import org.wpcleaner.lib.check.algorithm.reference.ReferenceName;

record DefinedReference(
    ReferenceName name,
    Reference reference,
    CompleteTagElement element,
    String rawContent,
    String text) {

  static Optional<DefinedReference> of(final PageAnalysis analysis, final Reference reference) {
    if (reference.name() == null
        || !(reference.element() instanceof final CompleteTagElement element)) {
      return Optional.empty();
    }
    final String rawContent =
        analysis.getText().substring(element.startTag().end(), element.endTag().begin());
    if (rawContent.isBlank()) {
      return Optional.empty();
    }
    return Optional.of(
        new DefinedReference(
            ReferenceName.of(reference), reference, element, rawContent, analysis.getText()));
  }

  int contentBegin() {
    return element.startTag().end();
  }

  int contentEnd() {
    return element.endTag().begin();
  }

  String content() {
    return rawContent.strip();
  }

  boolean hasSurroundingSpaces() {
    return !rawContent.equals(content());
  }

  String withTrimmedContent() {
    return text.substring(element.begin(), element.startTag().end())
        + content()
        + text.substring(element.endTag().begin(), element.end());
  }
}
