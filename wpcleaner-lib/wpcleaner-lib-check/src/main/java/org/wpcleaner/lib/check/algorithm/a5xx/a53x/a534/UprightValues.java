package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.comment.CommentedText;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.Replacement;

final class UprightValues {

  private static final Pattern UPRIGHT_PATTERN = Pattern.compile("\\d++(?:\\.\\d++)?|\\.\\d++");
  private static final Pattern VALID_UPRIGHT =
      Pattern.compile("\\+?+(?:\\d++(?:\\.\\d*+)?|\\.\\d++)");
  private static final Pattern UPRIGHT_SURE = Pattern.compile("\\d(?:\\.\\d++)?|\\.\\d++");
  private static final Pattern ZERO = Pattern.compile("0++(?:\\.0++)?|\\.0++");
  private static final List<Pattern> DELETABLE =
      List.of(
          Pattern.compile("\\d\\d++ *+px"),
          Pattern.compile("\\d++ *+x *+\\d++"),
          Pattern.compile("\\d++ *+x *+\\d++ *+px"),
          Pattern.compile("\\d++\\.\\d++ *+x *+\\d++\\.\\d++ *+px"));
  private static final String PIXEL_SUFFIX = "px";
  private static final String QUOTES = "[\"'“”«»]";
  private static final String SPACES = "\\s";

  private final List<String> uprightPrefixes;
  private final ElementContainment containment;
  private final CommentedText commentedText;
  private final int algorithm;

  UprightValues(
      final PageAnalysis analysis, final List<String> uprightPrefixes, final int algorithm) {
    this.uprightPrefixes = uprightPrefixes;
    this.containment = new ElementContainment(analysis);
    this.commentedText = new CommentedText(analysis.getText(), analysis.getComments());
    this.algorithm = algorithm;
  }

  Stream<CheckError> errors(final ImageElement image, final ImageOptions options) {
    return options.all().stream()
        .filter(parameter -> ImageParameter.UPRIGHT.equals(parameter.magicWord()))
        .flatMap(parameter -> errors(parameter).stream());
  }

  private Optional<CheckError> errors(final ImageParameter parameter) {
    final String withoutComments =
        commentedText.withoutComments(parameter.begin(), parameter.end());
    final String text = withoutComments.strip();
    final boolean commented = !withoutComments.equals(parameter.value());
    return uprightPrefixes.stream()
        .filter(text::startsWith)
        .findFirst()
        .flatMap(prefix -> error(parameter, prefix, text.substring(prefix.length()), commented));
  }

  private Optional<CheckError> error(
      final ImageParameter parameter,
      final String prefix,
      final String value,
      final boolean commented) {
    if (VALID_UPRIGHT.matcher(value.strip()).matches()) {
      return Optional.empty();
    }
    final boolean automaticAllowed =
        !commented && !containment.isInFunctionOrParameter(parameter.begin());
    final String normalized = normalize(value);
    final List<Replacement> replacements =
        Stream.of(
                replacementWithValue(prefix, normalized, automaticAllowed),
                replacementWithoutPixels(prefix, normalized),
                Optional.of(deletion(value, normalized, automaticAllowed)))
            .flatMap(Optional::stream)
            .toList();
    return Optional.of(ImageParameterRanges.error(algorithm, parameter, replacements));
  }

  private static Optional<Replacement> replacementWithValue(
      final String prefix, final String normalized, final boolean automaticAllowed) {
    if (!UPRIGHT_PATTERN.matcher(normalized).matches()) {
      return Optional.empty();
    }
    final boolean sure =
        UPRIGHT_SURE.matcher(normalized).matches() && !ZERO.matcher(normalized).matches();
    return Optional.of(
        ImageParameterRanges.replacementOption(prefix + normalized, sure && automaticAllowed));
  }

  private static Optional<Replacement> replacementWithoutPixels(
      final String prefix, final String normalized) {
    if (!normalized.endsWith(PIXEL_SUFFIX)) {
      return Optional.empty();
    }
    final String withoutPixels =
        normalized.substring(0, normalized.length() - PIXEL_SUFFIX.length());
    return UPRIGHT_PATTERN.matcher(withoutPixels).matches()
        ? Optional.of(ImageParameterRanges.replacementOption(prefix + withoutPixels, false))
        : Optional.empty();
  }

  private static Replacement deletion(
      final String value, final String normalized, final boolean automaticAllowed) {
    final boolean automatic =
        automaticAllowed
            && (normalized.isEmpty()
                || ZERO.matcher(normalized).matches()
                || DELETABLE.stream()
                    .anyMatch(pattern -> pattern.matcher(value.strip()).matches()));
    return ImageParameterRanges.removal(automatic);
  }

  private static String normalize(final String value) {
    final String cleaned =
        value.replace(',', '.').replaceAll(QUOTES, "").replaceAll(SPACES, "").strip();
    return cleaned.startsWith("O") ? "0" + cleaned.substring(1) : cleaned;
  }
}
