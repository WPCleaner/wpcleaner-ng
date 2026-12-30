package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.PageAnalysisCacheKey;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.algorithm.InnermostFinder;
import org.wpcleaner.lib.check.algorithm.Outermost;

record ContentParts(List<ContentPart> parts, InnermostFinder<Element> containers) {

  private static final PageAnalysisCacheKey<ContentParts> CACHE_KEY =
      new PageAnalysisCacheKey<>(ContentParts::compute);
  private static final String INLINE_ATTRIBUTE = "inline";
  private static final Set<TagType> BLOCK_TAGS =
      Set.of(
          HtmlTagType.BLOCKQUOTE,
          HtmlTagType.CENTER,
          HtmlTagType.DIV,
          HtmlTagType.H1,
          HtmlTagType.H2,
          HtmlTagType.H3,
          HtmlTagType.H4,
          HtmlTagType.H5,
          HtmlTagType.H6,
          HtmlTagType.OL,
          HtmlTagType.P,
          HtmlTagType.TABLE,
          HtmlTagType.UL,
          WikiTagType.GALLERY,
          WikiTagType.POEM,
          WikiTagType.PRE,
          WikiTagType.REFERENCES,
          WikiTagType.SOURCE,
          WikiTagType.SYNTAXHIGHLIGHT);
  private static final List<String> BLOCK_IMAGE_OPTIONS =
      List.of(
          ImageParameter.CENTER,
          ImageParameter.FRAMED,
          ImageParameter.LEFT,
          ImageParameter.MANUAL_THUMB,
          ImageParameter.NONE,
          ImageParameter.RIGHT,
          ImageParameter.THUMBNAIL);

  static ContentParts of(final PageAnalysis analysis) {
    return analysis.getCached(CACHE_KEY);
  }

  private static ContentParts compute(final PageAnalysis analysis) {
    final List<ContentPart> parts =
        Stream.of(listTags(analysis), listLinks(analysis), listInvisibleParts(analysis))
            .flatMap(elements -> elements)
            .toList();
    final List<Element> containers =
        Stream.<Stream<? extends Element>>of(
                parts.stream(),
                analysis.getListItems().stream(),
                analysis.getTables().stream(),
                analysis.getTitles().stream())
            .<Element>flatMap(elements -> elements)
            .toList();
    return new ContentParts(parts, new InnermostFinder<>(containers));
  }

  private static Stream<ContentPart> listTags(final PageAnalysis analysis) {
    return Stream.concat(
        analysis.getCompleteTags().stream()
            .filter(tag -> !FormattingTags.contains(tag.startTag()))
            .map(tag -> ContentPart.of(tag, kindOf(tag.startTag()))),
        analysis.getTags().stream()
            .filter(tag -> tag.kind() == TagKind.SELF_CLOSING)
            .filter(tag -> !FormattingTags.contains(tag))
            .map(tag -> ContentPart.of(tag, kindOf(tag))));
  }

  private static ContentPart.Kind kindOf(final TagElement tag) {
    return tag.type().filter(BLOCK_TAGS::contains).isPresent()
            && tag.findAttribute(INLINE_ATTRIBUTE).isEmpty()
        ? ContentPart.Kind.BLOCK
        : ContentPart.Kind.INLINE;
  }

  private static Stream<ContentPart> listLinks(final PageAnalysis analysis) {
    return Stream.concat(
        analysis.getImages().stream().map(image -> ContentPart.of(image, kindOf(image))),
        Stream.<List<? extends Element>>of(analysis.getInternalLinks(), analysis.getExternalLinks())
            .flatMap(List::stream)
            .map(link -> ContentPart.of(link, ContentPart.Kind.INLINE)));
  }

  private static ContentPart.Kind kindOf(final ImageElement image) {
    return BLOCK_IMAGE_OPTIONS.stream().anyMatch(option -> image.findParameter(option).isPresent())
        ? ContentPart.Kind.BLOCK
        : ContentPart.Kind.INLINE;
  }

  private static Stream<ContentPart> listInvisibleParts(final PageAnalysis analysis) {
    return Stream.<List<? extends Element>>of(
            analysis.getCategories(),
            analysis.getComments(),
            analysis.getFunctions(),
            analysis.getLanguageLinks(),
            analysis.getParameters(),
            analysis.getTemplates())
        .flatMap(List::stream)
        .map(element -> ContentPart.of(element, ContentPart.Kind.INVISIBLE));
  }

  boolean isInsideContainer(final int index) {
    return containers.find(index).isPresent();
  }

  List<ContentPart> listOutermost(final int begin, final int end) {
    return Outermost.of(
        parts.stream().filter(part -> part.begin() >= begin && part.end() <= end).toList());
  }
}
