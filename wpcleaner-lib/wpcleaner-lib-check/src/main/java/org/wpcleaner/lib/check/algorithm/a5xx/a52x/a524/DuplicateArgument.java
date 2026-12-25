package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a524;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.wpcleaner.api.analysis.comment.CommentBuilder;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;
import org.wpcleaner.lib.check.algorithm.SkippedCharacters;
import org.wpcleaner.lib.check.algorithm.identifier.IdentifierTemplateParameter;

record DuplicateArgument(
    String text,
    TemplateElement template,
    List<IdentifierTemplateParameter> parameters,
    int existingIndex,
    int duplicateIndex) {

  private static final String TEMPLATE_START = "{{";
  private static final List<String> TABLE_SYNTAXES = List.of("{|", "|-");
  private static final String SPACES = " \u00A0";
  private static final char NEW_LINE = '\n';

  DuplicateArgument {
    parameters = List.copyOf(parameters);
  }

  CheckError createError(final DuplicateRules rules) {
    final IdentifierTemplateParameter existing = parameters.get(existingIndex);
    final IdentifierTemplateParameter duplicate = parameters.get(duplicateIndex);
    final String name = existing.name();
    final String existingValue = existing.parameter().value().strip();
    final String duplicateValue = duplicate.parameter().value().strip();
    final boolean identical = rules.areIdentical(template, name, existingValue, duplicateValue);
    final int begin = pipeIndex(existing.parameter());
    final int end = computeEnd(begin);
    final List<Suggestion> suggestions = new ArrayList<>();
    suggestions.add(new Information(describeValues(existingValue, duplicateValue, identical)));
    if (existingValue.equals(duplicateValue)
        || existingValue.isEmpty()
        || identical
        || rules.isIgnored(template, name, existingValue)) {
      suggestions.add(new Replacement("", isAutomatic(begin)));
    }
    if (!existingValue.isEmpty() && !isNumeric(name)) {
      suggestions.add(createCommentReplacement(begin, end));
    }
    return new CheckError(
        CheckAlgorithm524.ALGORITHM_NUMBER,
        begin,
        end,
        CheckErrorStatus.ERROR,
        suggestions,
        List.of(
            new RelatedArea(
                pipeIndex(duplicate.parameter()),
                duplicate.parameter().end(),
                GT._T("Duplicate argument"))));
  }

  private static int pipeIndex(final TemplateParameter parameter) {
    return parameter.begin() - 1;
  }

  private int computeEnd(final int begin) {
    final int nextPipe = pipeIndex(parameters.get(existingIndex + 1).parameter());
    final int beforeNextPipe = moveBeforeSpaces(nextPipe);
    if (!isNewLine(moveBeforeSpaces(begin)) && isNewLine(beforeNextPipe)) {
      return beforeNextPipe - 1;
    }
    return nextPipe;
  }

  private int moveBeforeSpaces(final int index) {
    int current = index;
    while (current > 0 && SPACES.indexOf(text.charAt(current - 1)) >= 0) {
      current--;
    }
    return current;
  }

  private boolean isNewLine(final int indexAfter) {
    return indexAfter > 0 && text.charAt(indexAfter - 1) == NEW_LINE;
  }

  private static String describeValues(
      final String existingValue, final String duplicateValue, final boolean identical) {
    if (existingValue.equals(duplicateValue)) {
      return GT._T("Both values are equal");
    }
    if (duplicateValue.isEmpty()) {
      return GT._T("Other value is empty");
    }
    if (identical) {
      return GT._T("Both values are identical");
    }
    return GT._T("Other value: %s", duplicateValue);
  }

  private boolean isAutomatic(final int begin) {
    final String name = parameters.get(existingIndex).name();
    if (name.isEmpty()
        || (!isUnnamedReplacedByNamed() && name.chars().anyMatch(Character::isDigit))) {
      return false;
    }
    final String beforeArgument = text.substring(template.begin() + TEMPLATE_START.length(), begin);
    return TABLE_SYNTAXES.stream().noneMatch(beforeArgument::contains);
  }

  private boolean isUnnamedReplacedByNamed() {
    return isUnnamed(existingIndex)
        && parameters.subList(existingIndex + 1, duplicateIndex).stream()
            .noneMatch(parameter -> parameter.parameter().name() == null);
  }

  private boolean isUnnamed(final int index) {
    return parameters.get(index).parameter().name() == null;
  }

  private static boolean isNumeric(final String name) {
    return name.chars().allMatch(Character::isDigit);
  }

  private Replacement createCommentReplacement(final int begin, final int end) {
    final int commentEnd = SkippedCharacters.WHITESPACE.backward(text, begin, end);
    return new Replacement(
        CommentBuilder.from(text.substring(begin, commentEnd)).build()
            + text.substring(commentEnd, end),
        GT._T("Comment"),
        false);
  }
}
