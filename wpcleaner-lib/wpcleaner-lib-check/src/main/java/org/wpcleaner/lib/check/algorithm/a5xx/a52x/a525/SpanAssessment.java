package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a525;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.awt.ComponentOrientation;
import java.util.Locale;
import java.util.Optional;
import org.wpcleaner.api.analysis.tag.TagAttribute;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

record SpanAssessment(
    boolean useless,
    boolean onlyGarbageAttributes,
    boolean anchorOrStyleClass,
    Optional<String> id) {

  private static final String LANG = "lang";
  private static final String DIR = "dir";
  private static final String CLASS = "class";
  private static final String ID = "id";
  private static final String LEFT_TO_RIGHT = "ltr";
  private static final String RIGHT_TO_LEFT = "rtl";
  private static final String TRANSLATION_TOOL_CLASS = "cx-segment";

  private enum AttributeKind {
    EMPTY,
    DEFAULT_OF_WIKI,
    TRANSLATION_TOOL_GARBAGE,
    ANCHOR,
    STYLE_CLASS,
    USEFUL
  }

  static SpanAssessment of(final TagElement tag, final WikiDefinition wiki) {
    boolean useless = true;
    boolean onlyGarbageAttributes = true;
    boolean anchorOrStyleClass = false;
    Optional<String> id = Optional.empty();
    for (final TagAttribute attribute : tag.attributes()) {
      final AttributeKind kind = classify(attribute, wiki);
      useless &= kind != AttributeKind.USEFUL;
      onlyGarbageAttributes &= kind == AttributeKind.TRANSLATION_TOOL_GARBAGE;
      anchorOrStyleClass |= kind == AttributeKind.ANCHOR || kind == AttributeKind.STYLE_CLASS;
      if (kind == AttributeKind.ANCHOR) {
        id = Optional.of(trimmedValue(attribute));
      }
    }
    return new SpanAssessment(useless, onlyGarbageAttributes, anchorOrStyleClass, id);
  }

  boolean hasOnlyAnchor(final TagElement tag) {
    return id.isPresent() && tag.attributes().size() == 1;
  }

  private static AttributeKind classify(final TagAttribute attribute, final WikiDefinition wiki) {
    final String value = trimmedValue(attribute);
    if (value.isEmpty()) {
      return AttributeKind.EMPTY;
    }
    final String name = attribute.name().toLowerCase(Locale.ROOT);
    if (LANG.equals(name) && value.equalsIgnoreCase(wiki.language())) {
      return AttributeKind.DEFAULT_OF_WIKI;
    }
    if (DIR.equals(name)) {
      return isOrientationOfWiki(value, wiki.orientation())
          ? AttributeKind.DEFAULT_OF_WIKI
          : AttributeKind.USEFUL;
    }
    if (isTranslationToolGarbage(name, value)) {
      return AttributeKind.TRANSLATION_TOOL_GARBAGE;
    }
    if (ID.equals(name)) {
      return AttributeKind.ANCHOR;
    }
    return CLASS.equals(name) ? AttributeKind.STYLE_CLASS : AttributeKind.USEFUL;
  }

  private static String trimmedValue(final TagAttribute attribute) {
    return attribute.value() == null ? "" : attribute.value().trim();
  }

  private static boolean isTranslationToolGarbage(final String name, final String value) {
    return (CLASS.equals(name) && TRANSLATION_TOOL_CLASS.equals(value))
        || "data-segmentid".equals(name)
        || "contenteditable".equals(name);
  }

  private static boolean isOrientationOfWiki(
      final String value, final ComponentOrientation orientation) {
    return (LEFT_TO_RIGHT.equalsIgnoreCase(value)
            && orientation == ComponentOrientation.LEFT_TO_RIGHT)
        || (RIGHT_TO_LEFT.equalsIgnoreCase(value)
            && orientation == ComponentOrientation.RIGHT_TO_LEFT);
  }
}
