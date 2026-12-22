package org.wpcleaner.api.analysis.wiki;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.comment.CommentedText;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.repository.magicword.MagicWord;

final class ImageParameterFactory {

  private static final List<String> MAGIC_WORD_PREFIXES = List.of("img_", "timedmedia_");
  private static final String ARGUMENT_PLACEHOLDER = "$1";
  private static final Set<String> GALLERY_MAGIC_WORDS =
      Set.of(
          ImageParameter.ALT,
          ImageParameter.CLASS,
          ImageParameter.LANG,
          ImageParameter.LINK,
          ImageParameter.PAGE,
          ImageParameter.WIDTH);
  private static final Pattern NUMERIC =
      Pattern.compile("[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?");
  private static final Pattern ANY = Pattern.compile(".*", Pattern.DOTALL);
  private static final Map<String, Pattern> ARGUMENT_PATTERNS =
      Map.of(
          ImageParameter.WIDTH, Pattern.compile("\\d*(x\\d*)?\\s*(px)?\\s*"),
          ImageParameter.PAGE, NUMERIC,
          ImageParameter.UPRIGHT, NUMERIC);

  private final List<MagicWord> imageMagicWords;
  private final CommentedText text;

  ImageParameterFactory(final List<MagicWord> magicWords, final CommentedText text) {
    this.imageMagicWords =
        magicWords.stream().filter(ImageParameterFactory::isImageMagicWord).toList();
    this.text = text;
  }

  private ImageParameterFactory(
      final List<MagicWord> magicWords, final Set<String> names, final CommentedText text) {
    this.imageMagicWords =
        magicWords.stream().filter(magicWord -> names.contains(magicWord.name())).toList();
    this.text = text;
  }

  static ImageParameterFactory forGallery(
      final List<MagicWord> magicWords, final CommentedText text) {
    return new ImageParameterFactory(magicWords, GALLERY_MAGIC_WORDS, text);
  }

  private static boolean isImageMagicWord(final MagicWord magicWord) {
    return MAGIC_WORD_PREFIXES.stream().anyMatch(magicWord.name()::startsWith);
  }

  ImageParameter create(final int begin, final int end) {
    final String value = text.text().substring(begin, end);
    final String trimmedValue = text.withoutComments(begin, end).trim();
    for (final MagicWord magicWord : imageMagicWords) {
      for (final String alias : magicWord.aliases()) {
        final Optional<ImageParameter> parameter =
            matchAlias(magicWord, alias, trimmedValue)
                .map(argument -> createParameter(begin, end, value, magicWord, argument));
        if (parameter.isPresent()) {
          return parameter.get();
        }
      }
    }
    return new ImageParameter(begin, end, value, null, null);
  }

  private static ImageParameter createParameter(
      final int begin,
      final int end,
      final String value,
      final MagicWord magicWord,
      final AliasArgument aliasArgument) {
    final String argument = aliasArgument.argument();
    if (argument == null) {
      return new ImageParameter(begin, end, value, magicWord.name(), null);
    }
    if (!ARGUMENT_PATTERNS.getOrDefault(magicWord.name(), ANY).matcher(argument).matches()) {
      return new ImageParameter(begin, end, value, null, null);
    }
    return new ImageParameter(begin, end, value, magicWord.name(), argument);
  }

  private static Optional<AliasArgument> matchAlias(
      final MagicWord magicWord, final String alias, final String value) {
    final int placeholderIndex = alias.indexOf(ARGUMENT_PLACEHOLDER);
    if (placeholderIndex < 0) {
      return areEqual(magicWord, alias, value)
          ? Optional.of(new AliasArgument(null))
          : Optional.empty();
    }
    final String prefix = alias.substring(0, placeholderIndex);
    final String suffix = alias.substring(placeholderIndex + ARGUMENT_PLACEHOLDER.length());
    if (value.length() < prefix.length() + suffix.length()) {
      return Optional.empty();
    }
    final String valuePrefix = value.substring(0, prefix.length());
    final String valueSuffix = value.substring(value.length() - suffix.length());
    if (!areEqual(magicWord, prefix, valuePrefix) || !areEqual(magicWord, suffix, valueSuffix)) {
      return Optional.empty();
    }
    return Optional.of(
        new AliasArgument(value.substring(prefix.length(), value.length() - suffix.length())));
  }

  private static boolean areEqual(
      final MagicWord magicWord, final String alias, final String value) {
    return magicWord.caseSensitive()
        ? alias.equals(value)
        : alias.toLowerCase(Locale.ROOT).equals(value.toLowerCase(Locale.ROOT));
  }

  private record AliasArgument(@Nullable String argument) {}
}
