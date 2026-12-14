package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a506;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.tag.TagElement;
import org.wpcleaner.api.analysis.tag.TagKind;
import org.wpcleaner.api.analysis.tag.WikiTagType;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm506 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 506;
  private static final String ATTRIBUTE_NAME = "name";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return Stream.concat(
            analysis.getCompleteTags(WikiTagType.REF).stream()
                .map(tag -> new ReferenceTag(tag.begin(), tag.end(), tag.startTag())),
            analysis.getTags().stream()
                .filter(tag -> tag.kind() == TagKind.SELF_CLOSING)
                .filter(tag -> tag.is(WikiTagType.REF))
                .map(tag -> new ReferenceTag(tag.begin(), tag.end(), tag)))
        .filter(reference -> hasNumericName(reference.startTag()))
        .sorted(Comparator.comparingInt(ReferenceTag::begin))
        .map(
            reference ->
                new CheckError(ALGORITHM_NUMBER, reference.begin(), reference.end(), List.of()))
        .toList();
  }

  private static boolean hasNumericName(final TagElement tag) {
    return tag.findAttributeValue(ATTRIBUTE_NAME)
        .map(String::trim)
        .filter(name -> !name.isEmpty())
        .filter(name -> name.chars().allMatch(Character::isDigit))
        .isPresent();
  }

  private record ReferenceTag(int begin, int end, TagElement startTag) {}
}
