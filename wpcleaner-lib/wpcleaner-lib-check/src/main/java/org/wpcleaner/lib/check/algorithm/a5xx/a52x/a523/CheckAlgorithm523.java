package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a523;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.gallery.GalleryImage;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.utils.GT;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@Component
public class CheckAlgorithm523 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 523;
  private static final String PARAMETER_MIN_SIZE = "min_size";
  private static final int DEFAULT_MIN_SIZE = 64;
  private static final String IMAGE_WIDTH = "img_width";
  private static final String IMAGE_PAGE = "img_page";
  private static final Pattern WIDTH_DIGITS = Pattern.compile("\\s*(\\d+)");
  private static final String SVG_EXTENSION = ".svg";

  private final CheckWikiConfigurationRepository checkWikiRepository;

  public CheckAlgorithm523(final CheckWikiConfigurationRepository checkWikiRepository) {
    this.checkWikiRepository = checkWikiRepository;
  }

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    final int minSize = getMinSize(analysis);
    return Stream.concat(
            analysis.getImages().stream().map(CheckAlgorithm523::toOccurrence),
            analysis.getGalleries().stream()
                .flatMap(gallery -> gallery.images().stream())
                .flatMap(image -> toOccurrence(image).stream()))
        .filter(occurrence -> isCandidate(occurrence, minSize))
        .sorted(Comparator.comparingInt(ImageOccurrence::begin))
        .collect(
            Collectors.groupingBy(ImageOccurrence::title, LinkedHashMap::new, Collectors.toList()))
        .values()
        .stream()
        .flatMap(CheckAlgorithm523::createErrors)
        .sorted(Comparator.comparingInt(CheckError::begin))
        .toList();
  }

  private int getMinSize(final PageAnalysis analysis) {
    return checkWikiRepository
        .getAlgorithmConfiguration(analysis.getWiki(), ALGORITHM_NUMBER)
        .getString(PARAMETER_MIN_SIZE)
        .flatMap(CheckAlgorithm523::parseSize)
        .orElse(DEFAULT_MIN_SIZE);
  }

  private static ImageOccurrence toOccurrence(final ImageElement image) {
    return new ImageOccurrence(image.begin(), image.end(), image.title(), image.parameters());
  }

  private static Optional<ImageOccurrence> toOccurrence(final GalleryImage image) {
    return Optional.ofNullable(image.title())
        .map(title -> new ImageOccurrence(image.begin(), image.end(), title, image.parameters()));
  }

  private static boolean isCandidate(final ImageOccurrence occurrence, final int minSize) {
    return !occurrence.title().text().toLowerCase(Locale.ROOT).endsWith(SVG_EXTENSION)
        && ImageParameter.findParameter(occurrence.parameters(), IMAGE_PAGE).isEmpty()
        && !isNarrowerThan(occurrence, minSize);
  }

  private static boolean isNarrowerThan(final ImageOccurrence occurrence, final int minSize) {
    return ImageParameter.findParameter(occurrence.parameters(), IMAGE_WIDTH)
        .map(ImageParameter::argument)
        .map(WIDTH_DIGITS::matcher)
        .filter(Matcher::lookingAt)
        .flatMap(matcher -> parseSize(matcher.group(1)))
        .filter(width -> width < minSize)
        .isPresent();
  }

  private static Optional<Integer> parseSize(final String size) {
    try {
      return Optional.of(Integer.parseInt(size.strip()));
    } catch (final NumberFormatException _) {
      return Optional.empty();
    }
  }

  private static Stream<CheckError> createErrors(final List<ImageOccurrence> occurrences) {
    final ImageOccurrence first = occurrences.getFirst();
    return occurrences.stream()
        .skip(1)
        .map(
            occurrence ->
                new CheckError(
                    ALGORITHM_NUMBER,
                    occurrence.begin(),
                    occurrence.end(),
                    CheckErrorStatus.ERROR,
                    List.of(),
                    List.of(new RelatedArea(first.begin(), first.end(), GT._T("First image")))));
  }

  private record ImageOccurrence(
      int begin, int end, PageTitle title, List<ImageParameter> parameters) {}
}
