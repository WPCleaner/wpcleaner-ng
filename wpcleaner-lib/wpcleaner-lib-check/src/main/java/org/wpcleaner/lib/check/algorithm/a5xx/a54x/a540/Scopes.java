package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a540;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.listitem.ListItemElement;
import org.wpcleaner.api.analysis.table.TableCaption;
import org.wpcleaner.api.analysis.table.TableElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.api.analysis.title.TitleElement;

record Scopes(String text, List<Scope> scopes) {

  private static final char NEW_LINE = '\n';
  private static final int INTERNAL_LINK_CLOSING_LENGTH = 2;
  private static final int EXTERNAL_LINK_CLOSING_LENGTH = 1;

  static Scopes of(final PageAnalysis analysis) {
    final List<Scope> scopes =
        Stream.of(
                analysis.getTitles().stream().map(Scopes::toScope),
                analysis.getListItems().stream().map(Scopes::toScope),
                analysis.getTables().stream().flatMap(Scopes::toCellScopes),
                analysis.getTables().stream()
                    .map(TableElement::caption)
                    .filter(caption -> caption != null)
                    .map(Scopes::toScope),
                analysis.getInternalLinks().stream().flatMap(Scopes::toLinkScopes),
                analysis.getExternalLinks().stream()
                    .filter(ExternalLinkElement::bracketed)
                    .flatMap(Scopes::toLinkScopes),
                analysis.getImages().stream()
                    .flatMap(image -> toCaptionScopes(image.findCaption())),
                analysis.getGalleries().stream()
                    .flatMap(gallery -> gallery.images().stream())
                    .flatMap(image -> toCaptionScopes(image.findCaption())),
                analysis.getTemplates().stream()
                    .flatMap(template -> template.parameters().stream())
                    .map(Scopes::toScope),
                analysis.getFunctions().stream()
                    .flatMap(function -> function.parameters().stream())
                    .map(Scopes::toScope),
                analysis.getCompleteTags().stream().map(Scopes::toScope))
            .<Scope>flatMap(stream -> stream)
            .toList();
    return new Scopes(analysis.getText(), scopes);
  }

  Scope find(final UnclosedQuotes quotes) {
    final List<Scope> containing =
        Stream.concat(Stream.of(lineScope(quotes)), scopes.stream())
            .filter(quotes::isInside)
            .toList();
    final Scope innermost = containing.stream().max(Comparator.comparingInt(Scope::begin)).get();
    final int end = containing.stream().mapToInt(Element::end).min().getAsInt();
    return new Scope(innermost.begin(), end, innermost.kind());
  }

  private Scope lineScope(final UnclosedQuotes quotes) {
    return new Scope(
        text.lastIndexOf(NEW_LINE, quotes.begin()) + 1, quotes.lineEnd(), ScopeKind.LINE);
  }

  private static Scope toScope(final TitleElement title) {
    return new Scope(title.begin() + title.level(), title.end() - title.level(), ScopeKind.TITLE);
  }

  private static Scope toScope(final ListItemElement item) {
    return new Scope(item.begin() + item.prefix().length(), item.end(), ScopeKind.LIST_ITEM);
  }

  private static Stream<Scope> toCellScopes(final TableElement table) {
    return table.rows().stream()
        .flatMap(row -> row.cells().stream())
        .map(cell -> new Scope(cell.contentBegin(), cell.end(), ScopeKind.TABLE_CELL));
  }

  private static Scope toScope(final TableCaption caption) {
    return new Scope(caption.contentBegin(), caption.end(), ScopeKind.TABLE_CAPTION);
  }

  private static Stream<Scope> toLinkScopes(final InternalLinkElement link) {
    return Stream.ofNullable(link.text())
        .map(linkText -> toLinkScope(link.end() - INTERNAL_LINK_CLOSING_LENGTH, linkText));
  }

  private static Stream<Scope> toLinkScopes(final ExternalLinkElement link) {
    return Stream.ofNullable(link.text())
        .map(linkText -> toLinkScope(link.end() - EXTERNAL_LINK_CLOSING_LENGTH, linkText));
  }

  private static Scope toLinkScope(final int textEnd, final String linkText) {
    return new Scope(textEnd - linkText.length(), textEnd, ScopeKind.LINK_TEXT);
  }

  private static Scope toScope(final CompleteTagElement tag) {
    final int contentBegin = tag.startTag().end();
    final int contentEnd = tag.endTag().begin();
    return new Scope(contentBegin, contentEnd, ScopeKind.TAG);
  }

  private static Stream<Scope> toCaptionScopes(final Optional<ImageParameter> imageCaption) {
    return imageCaption.stream()
        .map(caption -> new Scope(caption.begin(), caption.end(), ScopeKind.IMAGE_CAPTION));
  }

  private static Scope toScope(final TemplateParameter parameter) {
    return new Scope(
        parameter.end() - parameter.value().length(),
        parameter.end(),
        parameter.name() == null ? ScopeKind.UNNAMED_PARAMETER : ScopeKind.NAMED_PARAMETER);
  }
}
