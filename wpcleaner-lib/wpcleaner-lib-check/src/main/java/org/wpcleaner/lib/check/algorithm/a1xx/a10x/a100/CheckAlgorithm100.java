package org.wpcleaner.lib.check.algorithm.a1xx.a10x.a100;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagBuilder;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.TagType;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm100 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 100;
  private static final Set<TagType> LIST_TYPES = Set.of(HtmlTagType.OL, HtmlTagType.UL);
  private static final Set<TagType> LIST_TAG_TYPES =
      Set.of(HtmlTagType.LI, HtmlTagType.OL, HtmlTagType.UL);
  private static final Pattern WIKITEXT_LIST_ITEM_PREFIX = Pattern.compile("[#*]+[ \\t]*");
  private static final String PARAMETER_TEMPLATES = "templates";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm100(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<CompleteTagElement> completeListTags =
        analysis.getCompleteTags().stream()
            .filter(tag -> isOfType(tag.startTag(), LIST_TAG_TYPES))
            .toList();
    final Set<TagElement> matchedTags =
        completeListTags.stream()
            .flatMap(tag -> Stream.of(tag.startTag(), tag.endTag()))
            .collect(Collectors.toSet());
    final List<CompleteTagElement> lists =
        completeListTags.stream().filter(tag -> isOfType(tag.startTag(), LIST_TYPES)).toList();
    final List<TagElement> listTags =
        analysis.getTags().stream().filter(tag -> isOfType(tag, LIST_TAG_TYPES)).toList();
    final List<TemplateElement> itemStartTemplates = findItemStartTemplates(analysis);
    return listTags.stream()
        .filter(tag -> !matchedTags.contains(tag))
        .filter(tag -> !isItemInsideList(tag, lists))
        .filter(tag -> !isWikitextListItemStart(analysis.getText(), tag))
        .map(
            tag ->
                findItemStartTemplate(analysis.getText(), tag, listTags, itemStartTemplates)
                    .map(template -> createFalsePositive(tag, template))
                    .orElseGet(() -> createError(analysis.getText(), tag, listTags)))
        .toList();
  }

  private List<TemplateElement> findItemStartTemplates(final PageAnalysis analysis) {
    final CheckAlgorithmConfiguration configuration =
        checkWikiRepository
            .getConfiguration(analysis.getWiki())
            .getAlgorithm(ALGORITHM_NUMBER)
            .orElseGet(() -> new CheckAlgorithmConfiguration(ALGORITHM_NUMBER, Map.of()));
    final Set<PageTitle> templateTitles =
        configuration.getStrings(PARAMETER_TEMPLATES).stream()
            .map(String::trim)
            .filter(name -> !name.isEmpty())
            .flatMap(name -> analysis.normalizeTitle(name, CommonNamespaces.TEMPLATE.id).stream())
            .collect(Collectors.toSet());
    return analysis.getTemplates().stream()
        .filter(template -> templateTitles.contains(template.title()))
        .toList();
  }

  private static Optional<TemplateElement> findItemStartTemplate(
      final String text,
      final TagElement tag,
      final List<TagElement> listTags,
      final List<TemplateElement> itemStartTemplates) {
    if (tag.kind() != TagKind.END || !isOfType(tag, Set.of(HtmlTagType.LI))) {
      return Optional.empty();
    }
    return itemStartTemplates.stream()
        .filter(template -> template.end() <= tag.begin())
        .reduce((first, second) -> second)
        .filter(template -> isOnSameLine(text, template.end(), tag.begin()))
        .filter(template -> !hasListTagBetween(listTags, template.end(), tag.begin()));
  }

  private static CheckError createFalsePositive(
      final TagElement tag, final TemplateElement template) {
    return new CheckError(
        ALGORITHM_NUMBER,
        tag.begin(),
        tag.end(),
        CheckErrorStatus.FALSE_POSITIVE,
        List.of(),
        List.of(new RelatedArea(template.begin(), template.end(), GT._T("List item start"))));
  }

  private static boolean isOfType(final TagElement tag, final Set<TagType> types) {
    return tag.type().filter(types::contains).isPresent();
  }

  private static boolean isItemInsideList(
      final TagElement tag, final List<CompleteTagElement> lists) {
    return isOfType(tag, Set.of(HtmlTagType.LI))
        && lists.stream().anyMatch(list -> list.begin() < tag.begin() && tag.end() < list.end());
  }

  private static boolean isWikitextListItemStart(final String text, final TagElement tag) {
    final int lineStart = text.lastIndexOf('\n', tag.begin() - 1) + 1;
    return tag.kind() == TagKind.START
        && isOfType(tag, Set.of(HtmlTagType.LI))
        && WIKITEXT_LIST_ITEM_PREFIX.matcher(text.substring(lineStart, tag.begin())).matches();
  }

  private static CheckError createError(
      final String text, final TagElement tag, final List<TagElement> listTags) {
    return closeAtEndOfLine(text, tag, listTags)
        .orElseGet(
            () ->
                new CheckError(
                    ALGORITHM_NUMBER, tag.begin(), tag.end(), List.of(new Replacement("", false))));
  }

  private static Optional<CheckError> closeAtEndOfLine(
      final String text, final TagElement tag, final List<TagElement> listTags) {
    if (tag.kind() != TagKind.START
        || !isOfType(tag, Set.of(HtmlTagType.LI))
        || !isAtLineStart(text, tag.begin())) {
      return Optional.empty();
    }
    final int endOfLine = text.indexOf('\n', tag.end());
    if (endOfLine < 0
        || hasListTagBetween(listTags, tag.end(), endOfLine)
        || !hasListTagAt(listTags, endOfLine + 1)) {
      return Optional.empty();
    }
    final String closedItem =
        text.substring(tag.begin(), endOfLine)
            + TagBuilder.from(tag.name()).withKind(TagKind.END).build();
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER, tag.begin(), endOfLine, List.of(new Replacement(closedItem, true))));
  }

  private static boolean isAtLineStart(final String text, final int index) {
    int previous = index;
    while (previous > 0 && text.charAt(previous - 1) == ' ') {
      previous--;
    }
    return previous == 0 || text.charAt(previous - 1) == '\n';
  }

  private static boolean isOnSameLine(final String text, final int from, final int to) {
    return text.lastIndexOf('\n', to - 1) < from;
  }

  private static boolean hasListTagBetween(
      final List<TagElement> listTags, final int from, final int to) {
    return listTags.stream().anyMatch(tag -> from <= tag.begin() && tag.begin() < to);
  }

  private static boolean hasListTagAt(final List<TagElement> listTags, final int index) {
    return listTags.stream().anyMatch(tag -> tag.begin() == index);
  }
}
