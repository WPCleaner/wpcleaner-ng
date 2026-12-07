package org.wpcleaner.lib.check.algorithm.a0xx.a07x.a079;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.tag.CompleteTagElement;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.ExternalView;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.TextInput;

@Component
public class CheckAlgorithm079 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 79;
  private static final String UNAUTHORIZED_CHARACTERS = "[]";
  private static final char OPEN = '[';
  private static final char CLOSE = ']';
  private static final String REF_OPEN = "<ref>";
  private static final String REF_CLOSE = "</ref>";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final List<CompleteTagElement> refs =
        analysis.getCompleteTags().stream()
            .filter(
                tag -> WikiTagType.REF.getNormalizedName().equals(tag.startTag().normalizedName()))
            .toList();
    return analysis.getExternalLinks().stream()
        .filter(link -> link.text() == null || link.text().isBlank())
        .flatMap(link -> analyzeLink(analysis, refs, link).stream())
        .toList();
  }

  private static Optional<CheckError> analyzeLink(
      final PageAnalysis analysis,
      final List<CompleteTagElement> refs,
      final ExternalLinkElement link) {
    final Optional<CompleteTagElement> ref = refs.stream().filter(link::isInside).findFirst();
    if (!link.bracketed()
        && ref.filter(tag -> !isInTemplateInside(analysis, link, tag)).isEmpty()) {
      return Optional.empty();
    }
    final String text = analysis.getText();
    final int end = ref.map(tag -> findDescriptionEnd(text, link, tag)).orElse(link.end());
    final String description = text.substring(link.end(), end);
    return Optional.of(
        new CheckError(
            ALGORITHM_NUMBER,
            link.begin(),
            end,
            createSuggestions(text, link, ref.isPresent(), end, description)));
  }

  private static boolean isInTemplateInside(
      final PageAnalysis analysis, final ExternalLinkElement link, final CompleteTagElement ref) {
    return analysis.getTemplates().stream()
        .anyMatch(template -> link.isInside(template) && template.isInside(ref));
  }

  private static int findDescriptionEnd(
      final String text, final ExternalLinkElement link, final CompleteTagElement ref) {
    final int refEnd = ref.endTag().begin();
    int end = link.end();
    while (end < refEnd && text.charAt(end) != OPEN && text.charAt(end) != CLOSE) {
      end++;
    }
    return text.substring(link.end(), end).isBlank() ? link.end() : end;
  }

  private static List<Suggestion> createSuggestions(
      final String text,
      final ExternalLinkElement link,
      final boolean inRef,
      final int end,
      final String description) {
    final String url = link.target();
    final List<Suggestion> suggestions = new ArrayList<>();
    suggestions.add(
        new TextInput(
            GT._T("Add a description..."),
            GT._T("What description would you like to use for the external link?"),
            OPEN + url + " ",
            CLOSE + description,
            UNAUTHORIZED_CHARACTERS));
    if (inRef) {
      if (!description.isEmpty()) {
        suggestions.add(
            new Replacement(
                link.bracketed()
                    ? OPEN + url + " " + description.trim() + CLOSE
                    : OPEN + text.substring(link.begin(), end) + CLOSE,
                false));
      }
      if (link.bracketed()) {
        suggestions.add(new Replacement(url + description, false));
      }
    } else {
      suggestions.add(
          new Replacement(REF_OPEN + url + REF_CLOSE, GT._T("Convert into <ref> tag"), false));
      suggestions.add(
          new TextInput(
              GT._T("Add a description and convert into <ref> tag"),
              GT._T("What description would you like to use for the external link?"),
              REF_OPEN + OPEN + url + " ",
              CLOSE + REF_CLOSE,
              UNAUTHORIZED_CHARACTERS));
    }
    suggestions.add(new ExternalView(GT._T("External Viewer"), url));
    return suggestions;
  }
}
