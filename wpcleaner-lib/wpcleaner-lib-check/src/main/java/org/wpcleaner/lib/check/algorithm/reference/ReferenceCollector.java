package org.wpcleaner.lib.check.algorithm.reference;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.lib.check.algorithm.InnermostFinder;

public final class ReferenceCollector {

  private static final String GROUP = "group";
  private static final String NAME = "name";

  private final PageAnalysis analysis;
  private final ReferencesTemplateDefinitions referencesTemplates;
  private final InnermostFinder<TemplateElement> templates;
  private final List<CompleteTagElement> completeReferences;

  public ReferenceCollector(
      final PageAnalysis analysis, final ReferencesTemplateDefinitions referencesTemplates) {
    this.analysis = analysis;
    this.referencesTemplates = referencesTemplates;
    this.templates = new InnermostFinder<>(analysis.getTemplates());
    this.completeReferences = analysis.getCompleteTags(WikiTagType.REFERENCES);
  }

  public static boolean hasSeveralCompleteRefs(final PageAnalysis analysis) {
    return analysis.getCompleteTags(WikiTagType.REF).size() > 1;
  }

  public List<Reference> findReferences() {
    final Map<TagElement, CompleteTagElement> completeRefs =
        analysis.getCompleteTags(WikiTagType.REF).stream()
            .collect(Collectors.toMap(CompleteTagElement::startTag, Function.identity()));
    return analysis.getTags().stream()
        .filter(tag -> tag.is(WikiTagType.REF))
        .flatMap(tag -> createReference(tag, completeRefs.get(tag)).stream())
        .toList();
  }

  private Optional<Reference> createReference(
      final TagElement tag, @Nullable final CompleteTagElement completeTag) {
    if (tag.kind() == TagKind.SELF_CLOSING) {
      return Optional.of(createReference(tag, tag, ""));
    }
    if (completeTag == null) {
      return Optional.empty();
    }
    return Optional.of(
        createReference(
            completeTag,
            tag,
            analysis.getText().substring(tag.end(), completeTag.endTag().begin()).trim()));
  }

  private Reference createReference(
      final Element element, final TagElement startTag, final String content) {
    return new Reference(
        element,
        startTag,
        findGroup(startTag),
        findAttributeValue(startTag, NAME).filter(name -> !name.isEmpty()).orElse(null),
        content,
        findLocation(startTag));
  }

  private String findGroup(final TagElement tag) {
    final Optional<String> group = findAttributeValue(tag, GROUP);
    if (group.isPresent()) {
      return group.get();
    }
    final Optional<CompleteTagElement> references = findSurroundingReferences(tag);
    if (references.isPresent()) {
      return findAttributeValue(references.get().startTag(), GROUP).orElse("");
    }
    return templates
        .find(tag.begin())
        .filter(referencesTemplates::contains)
        .map(referencesTemplates::findGroup)
        .orElse("");
  }

  private ReferenceLocation findLocation(final TagElement tag) {
    if (findSurroundingReferences(tag).isPresent()) {
      return ReferenceLocation.REFERENCES_TAG;
    }
    final Optional<TemplateElement> template = templates.find(tag.begin());
    if (template.isEmpty()) {
      return ReferenceLocation.TEXT;
    }
    return referencesTemplates.contains(template.get())
        ? ReferenceLocation.REFERENCES_TEMPLATE
        : ReferenceLocation.TEMPLATE;
  }

  private Optional<CompleteTagElement> findSurroundingReferences(final TagElement tag) {
    return completeReferences.stream()
        .filter(tag::isInside)
        .max(Comparator.comparingInt(Element::begin));
  }

  public List<ReferencesElement> findReferencesElements() {
    return Stream.concat(
            analysis.getTags().stream()
                .filter(tag -> tag.is(WikiTagType.REFERENCES))
                .flatMap(this::createReferencesElement),
            analysis.getTemplates().stream()
                .filter(referencesTemplates::contains)
                .map(
                    template ->
                        new ReferencesElement(referencesTemplates.findGroup(template), template)))
        .toList();
  }

  private Stream<ReferencesElement> createReferencesElement(final TagElement tag) {
    final String group = findAttributeValue(tag, GROUP).orElse("");
    if (tag.kind() == TagKind.SELF_CLOSING) {
      return Stream.of(new ReferencesElement(group, tag));
    }
    return completeReferences.stream()
        .filter(references -> references.startTag().equals(tag))
        .map(references -> new ReferencesElement(group, references));
  }

  private static Optional<String> findAttributeValue(final TagElement tag, final String name) {
    return tag.findAttribute(name)
        .map(attribute -> Objects.requireNonNullElse(attribute.value(), "").trim());
  }
}
