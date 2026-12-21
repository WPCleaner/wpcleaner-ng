package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentBuilder;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

final class DuplicateOptions {

  private static final Pattern WIDTH_VALUE = Pattern.compile("\\d+|\\d*x\\d+");
  private static final int MINIMUM_DUPLICATES_WITHOUT_DESCRIPTION = 3;
  private static final int MINIMUM_DUPLICATES = 2;

  private final PageAnalysis analysis;
  private final ElementContainment containment;
  private final int algorithm;

  DuplicateOptions(final PageAnalysis analysis, final int algorithm) {
    this.analysis = analysis;
    this.containment = new ElementContainment(analysis);
    this.algorithm = algorithm;
  }

  Stream<CheckError> errors(final ImageOptions options) {
    final boolean withoutDescription = options.descriptions().isEmpty();
    return options.groups().stream().flatMap(group -> errors(group, withoutDescription));
  }

  private Stream<CheckError> errors(final OptionGroup group, final boolean withoutDescription) {
    final List<ImageParameter> parameters = group.parameters();
    final int minimum =
        group.mayBeDescription() && withoutDescription
            ? MINIMUM_DUPLICATES_WITHOUT_DESCRIPTION
            : MINIMUM_DUPLICATES;
    if (parameters.size() < minimum) {
      return Stream.empty();
    }
    final boolean keepLast = isLastOneKept(parameters.getFirst());
    final ImageParameter kept = keepLast ? parameters.getLast() : parameters.getFirst();
    final List<ImageParameter> removed =
        keepLast
            ? parameters.subList(0, parameters.size() - 1)
            : parameters.subList(1, parameters.size());
    final boolean commentRemovedValues = ImageOptionKinds.ALT.equals(kept.magicWord());
    return IntStream.range(0, removed.size())
        .boxed()
        .flatMap(index -> errors(kept, removed, index, commentRemovedValues));
  }

  private static boolean isLastOneKept(final ImageParameter first) {
    return ImageOptionKinds.ALT.equals(first.magicWord())
        || ImageOptionKinds.UPRIGHT.equals(first.magicWord())
        || ImageOptionKinds.WIDTH.equals(first.magicWord());
  }

  private Stream<CheckError> errors(
      final ImageParameter kept,
      final List<ImageParameter> removed,
      final int index,
      final boolean commentRemovedValues) {
    final ImageParameter duplicate = removed.get(index);
    final boolean outsideFunction = !containment.isInFunctionOrParameter(duplicate.begin());
    final boolean keptIsIncorrect = !isCorrect(kept);
    final Stream<CheckError> keptRemoval =
        keptIsIncorrect && index == 0 && isCorrect(duplicate)
            ? Stream.of(
                ImageParameterRanges.error(
                    algorithm, kept, List.of(ImageParameterRanges.removal(outsideFunction))))
            : Stream.empty();
    final boolean automatic = outsideFunction && !(keptIsIncorrect && isCorrect(duplicate));
    final CheckError duplicateRemoval =
        ImageParameterRanges.error(
            algorithm, duplicate, List.of(ImageParameterRanges.removal(automatic)));
    final boolean commentValue =
        commentRemovedValues
            && removed.subList(0, index + 1).stream()
                .allMatch(other -> isCorrect(other) && !other.value().equals(kept.value()));
    final Stream<CheckError> comment =
        commentValue ? Stream.of(commentError(kept, duplicate, automatic)) : Stream.empty();
    return Stream.of(keptRemoval, Stream.of(duplicateRemoval), comment).flatMap(errors -> errors);
  }

  private CheckError commentError(
      final ImageParameter kept, final ImageParameter duplicate, final boolean automatic) {
    final String text = analysis.getText();
    final String replacement =
        ImageParameterRanges.withSeparator(text, kept)
            + CommentBuilder.from(text.substring(duplicate.begin(), duplicate.end())).build();
    return ImageParameterRanges.error(
        algorithm, kept, List.of(new Replacement(replacement, automatic)));
  }

  private static boolean isCorrect(final ImageParameter parameter) {
    final String argument = parameter.argument();
    final String magicWord = parameter.magicWord();
    if (argument == null || magicWord == null) {
      return true;
    }
    return switch (magicWord) {
      case ImageOptionKinds.ALT -> !argument.isBlank();
      case ImageOptionKinds.WIDTH -> WIDTH_VALUE.matcher(argument.strip()).matches();
      default -> true;
    };
  }
}
