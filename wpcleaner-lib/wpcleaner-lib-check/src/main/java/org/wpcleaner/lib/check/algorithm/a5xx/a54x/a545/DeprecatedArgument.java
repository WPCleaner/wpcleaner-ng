package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a545;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Information;
import org.wpcleaner.lib.check.Replacement;
import org.wpcleaner.lib.check.Suggestion;

record DeprecatedArgument(PageAnalysis analysis, TemplateArguments arguments, int index) {

  CheckError createError(final boolean automaticAllowed) {
    final ArgumentText argument =
        new ArgumentText(
            analysis.getText(), analysis.getComments(), arguments.get(index).parameter());
    final List<Suggestion> suggestions = new ArrayList<>();
    final String explanation = arguments.explanationAt(index);
    if (!explanation.isEmpty()) {
      suggestions.add(new Information(explanation));
    }
    if (!arguments.isShiftingUnnamedParameters(index)) {
      addReplacements(suggestions, argument, automaticAllowed);
    }
    return new CheckError(
        CheckAlgorithm545.ALGORITHM_NUMBER, argument.begin(), argument.end(), suggestions);
  }

  private void addReplacements(
      final List<Suggestion> suggestions,
      final ArgumentText argument,
      final boolean automaticAllowed) {
    final String value = arguments.get(index).parameter().value().strip();
    final Optional<ParameterTarget> target = arguments.targetAt(index);
    final Optional<Replacement> rewriting =
        target.flatMap(
            newTarget ->
                argument
                    .rewrite(newTarget)
                    .map(
                        newText ->
                            new Replacement(
                                newText,
                                GT._T("Replace by %s", newTarget.name() + "=" + newTarget.value()),
                                automaticAllowed
                                    && !arguments.isDefinedElsewhere(newTarget.name(), index))));
    rewriting.ifPresent(suggestions::add);
    final boolean redundant =
        value.isEmpty()
            ? !arguments.isDefinedElsewhere(arguments.get(index).name(), index)
            : target.filter(this::isAlreadyDefined).isPresent();
    final boolean alreadyAutomatic = rewriting.filter(Replacement::automatic).isPresent();
    suggestions.add(
        new Replacement(
            argument.delete(),
            GT._T("Delete parameter"),
            automaticAllowed && redundant && !alreadyAutomatic));
    if (!value.isEmpty()) {
      suggestions.add(new Replacement(argument.comment(), GT._T("Comment"), false));
    }
  }

  private boolean isAlreadyDefined(final ParameterTarget target) {
    return !target.name().equals(arguments.get(index).name())
        && arguments.valueOf(target.name()).filter(target.value()::equals).isPresent();
  }
}
