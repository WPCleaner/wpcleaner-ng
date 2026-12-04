package org.wpcleaner.lib.check.algorithm.a0xx.a04x.a042;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.HtmlTagType;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.algorithm.tag.UnwantedTags;

@Component
public class CheckAlgorithm042 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 42;
  private static final UnwantedTags UNWANTED_TAGS = new UnwantedTags(Set.of(HtmlTagType.STRIKE));
  private static final List<Replacement> DELETION = List.of(new Replacement("", false));
  private static final List<HtmlTagType> REPLACEMENT_TYPES =
      List.of(HtmlTagType.DEL, HtmlTagType.S);

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final String text = analysis.getText();
    return UNWANTED_TAGS.find(analysis).stream()
        .map(
            tag ->
                new CheckError(ALGORITHM_NUMBER, tag.begin(), tag.end(), replacements(text, tag)))
        .toList();
  }

  private static List<Replacement> replacements(final String text, final TagElement tag) {
    if (tag.kind() == TagKind.SELF_CLOSING) {
      return DELETION;
    }
    final String tagText = text.substring(tag.begin(), tag.end());
    final int nameBegin = tagText.indexOf(tag.name());
    final String beforeName = tagText.substring(0, nameBegin);
    final String afterName = tagText.substring(nameBegin + tag.name().length());
    return REPLACEMENT_TYPES.stream()
        .map(type -> new Replacement(beforeName + type.getNormalizedName() + afterName, false))
        .toList();
  }
}
