package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a534;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.image.ImageParameter;

record ImageOptions(
    List<ImageParameter> all, List<ImageParameter> descriptions, List<OptionGroup> groups) {

  ImageOptions {
    all = List.copyOf(all);
    descriptions = List.copyOf(descriptions);
    groups = List.copyOf(groups);
  }

  static ImageOptions of(final ImageElement image, final List<String> uprightPrefixes) {
    final List<ImageParameter> all =
        image.parameters().stream()
            .map(parameter -> recognizeUpright(parameter, uprightPrefixes))
            .toList();
    final List<ImageParameter> descriptions =
        all.stream().filter(parameter -> parameter.magicWord() == null).toList();
    final List<OptionGroup> exclusiveGroups =
        Stream.of(
                ImageOptionKinds.FRAME_FORMATS,
                ImageOptionKinds.HORIZONTAL_ALIGNMENTS,
                ImageOptionKinds.VERTICAL_ALIGNMENTS)
            .map(kinds -> new OptionGroup(withKinds(all, kinds), false))
            .toList();
    final Map<String, List<ImageParameter>> otherOptions =
        all.stream()
            .filter(parameter -> parameter.magicWord() != null)
            .filter(parameter -> !ImageOptionKinds.isExclusive(parameter.magicWord()))
            .collect(
                Collectors.groupingBy(
                    ImageParameter::magicWord, LinkedHashMap::new, Collectors.toList()));
    final List<OptionGroup> groups =
        Stream.concat(
                exclusiveGroups.stream(),
                otherOptions.values().stream().map(options -> new OptionGroup(options, true)))
            .toList();
    return new ImageOptions(all, descriptions, groups);
  }

  private static List<ImageParameter> withKinds(
      final List<ImageParameter> parameters, final Set<String> kinds) {
    return parameters.stream()
        .filter(parameter -> parameter.magicWord() != null)
        .filter(parameter -> kinds.contains(parameter.magicWord()))
        .toList();
  }

  private static ImageParameter recognizeUpright(
      final ImageParameter parameter, final List<String> uprightPrefixes) {
    final boolean malformedUpright =
        parameter.magicWord() == null
            && uprightPrefixes.stream().anyMatch(parameter.value().strip()::startsWith);
    return malformedUpright
        ? new ImageParameter(
            parameter.begin(), parameter.end(), parameter.value(), ImageOptionKinds.UPRIGHT, null)
        : parameter;
  }
}
