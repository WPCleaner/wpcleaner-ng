package org.wpcleaner.lib.check.algorithm.a0xx.a09x.a090;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.specialpage.SpecialPage;
import org.wpcleaner.api.repository.specialpage.SpecialPageRepository;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.TextInput;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;
import org.wpcleaner.lib.check.algorithm.link.ArticleLink;
import org.wpcleaner.lib.check.algorithm.link.ArticleUrl;
import org.wpcleaner.lib.check.algorithm.link.BracketedArticleLink;
import org.wpcleaner.lib.check.configuration.TemplateDefinition;

final class ExternalLinkAnalyzer {

  private static final String PREFIX_INDEX = "Prefixindex";
  private static final char PIPE = '|';
  private static final String LINK_END = "]]";
  private static final String UNAUTHORIZED_CHARACTERS = "[]\"";

  private final PageAnalysis analysis;
  private final ArticleLinkTemplates templates;
  private final List<TemplateDefinition> linkTemplates;
  private final SpecialPageRepository specialPageRepository;

  ExternalLinkAnalyzer(
      final PageAnalysis analysis,
      final ArticleLinkTemplates templates,
      final List<TemplateDefinition> linkTemplates,
      final SpecialPageRepository specialPageRepository) {
    this.analysis = analysis;
    this.templates = templates;
    this.linkTemplates = linkTemplates;
    this.specialPageRepository = specialPageRepository;
  }

  Optional<CheckError> analyze(final ExternalLinkElement link) {
    return ArticleUrl.of(analysis.getWiki(), link.target())
        .map(url -> ArticleLink.of(analysis, link, url, linkTemplates))
        .map(articleLink -> analyzeLink(link, articleLink))
        .or(() -> analyzePipe(link))
        .or(() -> analyzeRevisionWithoutTitle(link));
  }

  private Optional<CheckError> analyzePipe(final ExternalLinkElement link) {
    if (!link.bracketed() || link.target().indexOf(PIPE) < 0) {
      return Optional.empty();
    }
    return BracketedArticleLink.of(analysis, link)
        .map(
            articleLink ->
                new CheckError(
                    CheckAlgorithm090.ALGORITHM_NUMBER,
                    articleLink.begin(),
                    articleLink.end(),
                    List.of(new Replacement(articleLink.internalLink(), false))));
  }

  private Optional<CheckError> analyzeRevisionWithoutTitle(final ExternalLinkElement link) {
    if (!ArticleUrl.isRevisionWithoutTitle(analysis.getWiki(), link.target())) {
      return Optional.empty();
    }
    return Optional.of(
        new CheckError(
            CheckAlgorithm090.ALGORITHM_NUMBER,
            link.begin(),
            link.end(),
            List.of(
                new ExternalView(
                    GT._T("External Viewer"), ArticleUrl.toViewedUrl(link.target())))));
  }

  private CheckError analyzeLink(final ExternalLinkElement link, final ArticleLink initialLink) {
    final Optional<CompleteTagElement> ref =
        analysis.getCompleteTags(WikiTagType.REF).stream().filter(link::isInside).findFirst();
    final ArticleLink articleLink =
        ref.filter(tag -> isFullContent(analysis.getText(), tag, initialLink)).isPresent()
            ? initialLink.withoutAutomatic()
            : initialLink;
    final Optional<CheckError> refError = ref.flatMap(tag -> analyzeRef(tag, articleLink));
    if (refError.isPresent()) {
      return refError.get();
    }
    final Set<Replacement> replacements = new LinkedHashSet<>();
    templates.createReplacements(articleLink, isPrefixIndex(articleLink)).stream()
        .map(replacement -> new Replacement(replacement, false))
        .forEach(replacements::add);
    final String text = articleLink.text();
    if (text == null) {
      final int textEnd =
          SkippedCharacters.SPACES.backward(analysis.getText(), articleLink.begin());
      final int textBegin = textEnd - articleLink.url().title().length();
      if (replacements.isEmpty()
          && textBegin >= 0
          && articleLink.isSameTitle(analysis.getText().substring(textBegin, textEnd))) {
        return new CheckError(
            CheckAlgorithm090.ALGORITHM_NUMBER,
            textBegin,
            articleLink.end(),
            List.of(
                new Replacement(
                    articleLink.internalLink(analysis.getText().substring(textBegin, textEnd)),
                    articleLink.automatic())));
      }
      replacements.add(new Replacement(articleLink.internalLink(null), false));
      return new CheckError(
          CheckAlgorithm090.ALGORITHM_NUMBER,
          articleLink.begin(),
          articleLink.end(),
          Stream.<Suggestion>concat(replacements.stream(), Stream.of(createTextInput(articleLink)))
              .toList());
    }
    replacements.add(new Replacement(articleLink.internalLink(text), articleLink.automatic()));
    replacements.add(new Replacement(text, false));
    return new CheckError(
        CheckAlgorithm090.ALGORITHM_NUMBER,
        articleLink.begin(),
        articleLink.end(),
        List.copyOf(replacements));
  }

  private TextInput createTextInput(final ArticleLink articleLink) {
    final String emptyLink = articleLink.internalLink("");
    return new TextInput(
        GT._T("Convert into an internal link"),
        GT._T("What text should be displayed by the link?"),
        emptyLink.substring(0, emptyLink.length() - LINK_END.length()),
        LINK_END,
        UNAUTHORIZED_CHARACTERS);
  }

  private boolean isPrefixIndex(final ArticleLink link) {
    return Optional.ofNullable(link.title())
        .filter(title -> title.namespace() == CommonNamespaces.SPECIAL.id)
        .flatMap(title -> specialPageRepository.findSpecialPage(analysis.getWiki(), title.text()))
        .map(SpecialPage::realName)
        .filter(PREFIX_INDEX::equals)
        .isPresent();
  }

  private boolean isFullContent(
      final String text, final CompleteTagElement tag, final ArticleLink link) {
    return SkippedCharacters.SPACES.backward(text, link.begin()) <= tag.startTag().end()
        && SkippedCharacters.SPACES.forward(text, link.end()) >= tag.endTag().begin();
  }

  private Optional<CheckError> analyzeRef(final CompleteTagElement ref, final ArticleLink link) {
    final String text = analysis.getText();
    final int before = SkippedCharacters.SPACES.backward(text, ref.begin());
    final Optional<InternalLinkElement> previousLink =
        analysis.getInternalLinks().stream()
            .filter(internalLink -> internalLink.end() == before)
            .filter(
                internalLink -> link.title() != null && link.title().equals(internalLink.title()))
            .findFirst();
    if (previousLink.isPresent()) {
      return Optional.of(
          new CheckError(
              CheckAlgorithm090.ALGORITHM_NUMBER,
              previousLink.get().begin(),
              ref.end(),
              List.of(
                  new Replacement(
                      text.substring(previousLink.get().begin(), previousLink.get().end()),
                      false))));
    }
    final int textBegin = before - link.url().title().length();
    if (textBegin < 0 || !link.isSameTitle(text.substring(textBegin, before))) {
      return Optional.empty();
    }
    return Optional.of(
        new CheckError(
            CheckAlgorithm090.ALGORITHM_NUMBER,
            textBegin,
            ref.end(),
            List.of(new Replacement(link.internalLink(text.substring(textBegin, before)), false))));
  }
}
