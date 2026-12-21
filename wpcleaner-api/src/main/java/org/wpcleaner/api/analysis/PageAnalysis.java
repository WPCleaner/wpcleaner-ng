package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.behaviorswitch.BehaviorSwitchElement;
import org.wpcleaner.api.analysis.category.CategoryElement;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.formatting.FormattingElement;
import org.wpcleaner.api.analysis.function.FunctionElement;
import org.wpcleaner.api.analysis.gallery.GalleryElement;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.include.IncludeAreaElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;
import org.wpcleaner.api.analysis.interwikilink.InterwikiLinkElement;
import org.wpcleaner.api.analysis.languagelink.LanguageLinkElement;
import org.wpcleaner.api.analysis.listitem.ListItemElement;
import org.wpcleaner.api.analysis.magiclink.MagicLinkElement;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.analysis.paragraph.ParagraphElement;
import org.wpcleaner.api.analysis.parameter.ParameterElement;
import org.wpcleaner.api.analysis.preformatted.PreformattedElement;
import org.wpcleaner.api.analysis.preprocessor.PreprocessorContainer;
import org.wpcleaner.api.analysis.redirect.RedirectElement;
import org.wpcleaner.api.analysis.table.TableElement;
import org.wpcleaner.api.analysis.tag.ClosedTagElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.TagContainer;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.timeline.TimelineContainer;
import org.wpcleaner.api.analysis.timeline.TimelineLinkElement;
import org.wpcleaner.api.analysis.title.TitleElement;
import org.wpcleaner.api.analysis.wiki.WikiContainer;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.repository.linktrail.LinkTrail;
import org.wpcleaner.api.repository.magicword.MagicWord;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.Namespace;
import org.wpcleaner.api.repository.protocol.Protocol;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

// Entry point of the analysis: gives access to every kind of element found in the page
@SuppressWarnings({"PMD.CouplingBetweenObjects", "PMD.ExcessiveImports"})
public final class PageAnalysis {

  private static final String WINDOWS_LINE_END = "\r\n";
  private static final String LINE_END = "\n";

  private final WikiDefinition wiki;
  private final String title;
  private final PageTitle pageTitle;
  private final PageTitleNormalizer titleNormalizer;
  private final List<Namespace> namespaces;
  private final String text;
  private final PreprocessorContainer preprocessor;
  private final TagContainer tags;
  private final WikiContainer wikiElements;
  private final TimelineContainer timelines;
  private final List<Interwiki> interwikis;
  private final LinkTrail linkTrail;
  private final List<MagicWord> magicWords;
  private final List<Protocol> protocols;
  private final Function<String, PageAnalysis> otherTextAnalyzer;
  private final Map<PageAnalysisCacheKey<?>, Object> cache = new ConcurrentHashMap<>();

  public PageAnalysis(
      final WikiDefinition wiki,
      final String title,
      final String text,
      final PageAnalysisRepositories repositories) {
    this.wiki = wiki;
    this.title = title;
    this.namespaces = repositories.namespaceRepository().getNamespaces(wiki);
    this.titleNormalizer = PageTitleNormalizer.of(namespaces);
    this.pageTitle =
        titleNormalizer
            .normalize(title, CommonNamespaces.MAIN.id)
            .orElseGet(() -> new PageTitle(CommonNamespaces.MAIN.id, title));
    this.text = text.replace(WINDOWS_LINE_END, LINE_END);
    this.preprocessor =
        new PreprocessorContainer(
            wiki,
            this.text,
            repositories.extensionTagRepository(),
            repositories.magicWordRepository(),
            titleNormalizer);
    this.tags = new TagContainer(this.text, preprocessor);
    this.wikiElements =
        new WikiContainer(wiki, this.text, preprocessor, tags, titleNormalizer, repositories);
    this.timelines = new TimelineContainer(this.text, preprocessor);
    this.interwikis = repositories.interwikiRepository().getInterwikis(wiki);
    this.linkTrail = repositories.linkTrailRepository().getLinkTrail(wiki);
    this.magicWords = repositories.magicWordRepository().getMagicWords(wiki);
    this.protocols = repositories.protocolRepository().getProtocols(wiki);
    this.otherTextAnalyzer = otherText -> new PageAnalysis(wiki, title, otherText, repositories);
  }

  public PageAnalysis withText(final String otherText) {
    final PageAnalysis other = otherTextAnalyzer.apply(otherText);
    cache.entrySet().stream()
        .filter(entry -> entry.getKey().isKeptForOtherTexts())
        .forEach(entry -> other.cache.put(entry.getKey(), entry.getValue()));
    return other;
  }

  public <T> void store(final PageAnalysisCacheKey<T> key, final T value) {
    if (!key.isKeptForOtherTexts()) {
      throw new IllegalArgumentException("Only values kept for other texts can be stored");
    }
    cache.put(key, value);
  }

  @SuppressWarnings("unchecked")
  public <T> T getCached(final PageAnalysisCacheKey<T> key) {
    final Object cached = cache.get(key);
    if (cached != null) {
      return (T) cached;
    }
    final T computed = key.compute(this);
    final Object previous = cache.putIfAbsent(key, computed);
    return previous == null ? computed : (T) previous;
  }

  public List<Interwiki> getInterwikis() {
    return interwikis;
  }

  public LinkTrail getLinkTrail() {
    return linkTrail;
  }

  public Optional<MagicWord> getMagicWord(final String name) {
    return magicWords.stream().filter(magicWord -> magicWord.name().equals(name)).findFirst();
  }

  public List<Protocol> getProtocols() {
    return protocols;
  }

  public WikiDefinition getWiki() {
    return wiki;
  }

  public String getTitle() {
    return title;
  }

  public PageTitle getPageTitle() {
    return pageTitle;
  }

  public Optional<Namespace> getNamespace(final int namespace) {
    return Namespace.findNamespace(namespaces, namespace);
  }

  public Optional<PageTitle> normalizeTitle(final String name, final int defaultNamespace) {
    return titleNormalizer.normalize(name, defaultNamespace);
  }

  public Optional<PageTitle> normalizeTemplateTitle(final String name) {
    return normalizeTitle(name, CommonNamespaces.TEMPLATE.id);
  }

  public Set<PageTitle> normalizeTemplateTitles(final Collection<String> names) {
    return names.stream()
        .flatMap(name -> normalizeTemplateTitle(name).stream())
        .collect(Collectors.toUnmodifiableSet());
  }

  public String getText() {
    return text;
  }

  public List<CommentElement> getComments() {
    return preprocessor.getComments();
  }

  public List<BehaviorSwitchElement> getBehaviorSwitches() {
    return wikiElements.getBehaviorSwitches();
  }

  public List<CategoryElement> getCategories() {
    return wikiElements.getCategories();
  }

  public List<IncludeAreaElement> getIncludeAreas() {
    return preprocessor.getIncludeAreas();
  }

  public List<ExternalLinkElement> getExternalLinks() {
    return wikiElements.getExternalLinks();
  }

  public List<FormattingElement> getFormattings() {
    return wikiElements.getFormattings();
  }

  public List<GalleryElement> getGalleries() {
    return wikiElements.getGalleries();
  }

  public List<TimelineLinkElement> getTimelineLinks() {
    return timelines.getLinks();
  }

  public List<ImageElement> getImages() {
    return wikiElements.getImages();
  }

  public List<InternalLinkElement> getInternalLinks() {
    return wikiElements.getInternalLinks();
  }

  public List<InterwikiLinkElement> getInterwikiLinks() {
    return wikiElements.getInterwikiLinks();
  }

  public List<LanguageLinkElement> getLanguageLinks() {
    return wikiElements.getLanguageLinks();
  }

  public List<ListItemElement> getListItems() {
    return wikiElements.getListItems();
  }

  public List<MagicLinkElement> getMagicLinks() {
    return wikiElements.getMagicLinks();
  }

  public List<ParagraphElement> getParagraphs() {
    return wikiElements.getParagraphs();
  }

  public List<PreformattedElement> getPreformattedBlocks() {
    return wikiElements.getPreformattedBlocks();
  }

  public List<TableElement> getTables() {
    return wikiElements.getTables();
  }

  public Optional<RedirectElement> getRedirect() {
    return wikiElements.getRedirect();
  }

  public List<TemplateElement> getTemplates() {
    return preprocessor.getTemplates();
  }

  public List<FunctionElement> getFunctions() {
    return preprocessor.getFunctions();
  }

  public List<ParameterElement> getParameters() {
    return preprocessor.getParameters();
  }

  public List<TitleElement> getTitles() {
    return preprocessor.getTitles();
  }

  public List<TagElement> getTags() {
    return tags.getTags();
  }

  public List<CompleteTagElement> getCompleteTags() {
    return tags.getCompleteTags();
  }

  public List<CompleteTagElement> getCompleteTags(final TagType type) {
    return tags.getCompleteTags().stream().filter(tag -> tag.is(type)).toList();
  }

  public List<ClosedTagElement> getClosedTags(final TagType type) {
    return Stream.concat(
            getCompleteTags(type).stream().map(ClosedTagElement::of),
            tags.getTags().stream()
                .filter(tag -> tag.kind() == TagKind.SELF_CLOSING)
                .filter(tag -> tag.is(type))
                .map(ClosedTagElement::ofSelfClosing))
        .sorted(Element.COMPARATOR)
        .toList();
  }
}
