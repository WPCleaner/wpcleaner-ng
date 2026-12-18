package org.wpcleaner.lib.check.algorithm.a5xx.a52x.a523;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.api.analysis.PageAnalysisTestFactory;
import org.wpcleaner.lib.check.CheckError;
import org.wpcleaner.lib.check.CheckErrorStatus;
import org.wpcleaner.lib.check.CheckSpringBootTest;
import org.wpcleaner.lib.check.RelatedArea;
import org.wpcleaner.lib.check.configuration.CheckAlgorithmParameters;
import org.wpcleaner.lib.check.configuration.CheckWikiConfiguration;
import org.wpcleaner.lib.check.configuration.CheckWikiConfigurationRepository;

@CheckSpringBootTest
class CheckAlgorithm523Test {

  private static final int ALGORITHM = 523;

  @Autowired private CheckAlgorithm523 algorithm;
  @Autowired private CheckWikiConfigurationRepository checkWikiRepository;

  @BeforeEach
  void setUp() {
    givenConfiguration(Map.of());
  }

  @DisplayName("should report each later occurrence of an image with the first one as related area")
  @Test
  void reportDuplicatedImages() {
    // GIVEN
    final String first = "[[Fichier:Paris.jpg|vignette|Paris]]";
    final String second = "[[File:Paris.jpg]]";
    final String third = "[[Image:paris.jpg|100px]]";
    final String otherFirst = "[[Fichier:Lyon.jpg]]";
    final String otherSecond = "[[Fichier:Lyon.jpg|vignette]]";
    final String text =
        first + " a " + otherFirst + " " + second + " b " + otherSecond + " " + third;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(
            error(text, second, first),
            error(text, otherSecond, otherFirst),
            error(text, third, first));
  }

  @DisplayName("should report images duplicated between galleries and links")
  @Test
  void reportImagesInGalleries() {
    // GIVEN
    final String first = "[[Fichier:Paris.jpg|vignette]]";
    final String inGallery = "Fichier:Paris.jpg|Paris";
    final String withoutNamespace = "Paris.jpg";
    final String text =
        first
            + "\n<gallery>\n"
            + inGallery
            + "\nFichier:Lyon.jpg\n"
            + withoutNamespace
            + "\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors)
        .containsExactly(error(text, inGallery, first), error(text, withoutNamespace, first));
  }

  @DisplayName("should keep an image of a gallery as the first occurrence")
  @Test
  void reportImagesAfterGalleries() {
    // GIVEN
    final String first = "Fichier:Lyon.jpg";
    final String second = "[[Fichier:Lyon.jpg|vignette]]";
    final String text = "<gallery>\n" + first + "\n</gallery>\n" + second;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, second, first));
  }

  @DisplayName("should ignore SVG images, images with a page and small images")
  @Test
  void ignoreSpecificImages() {
    // GIVEN
    final String text =
        "[[Fichier:Logo.svg]] [[Fichier:Logo.svg]] [[Fichier:Logo.SVG]] [[Fichier:Logo.SVG]]"
            + " [[Fichier:Livre.pdf|page=1]] [[Fichier:Livre.pdf|page=2]]"
            + " [[Fichier:Icone.png|20px]] [[Fichier:Icone.png|63x100px]]"
            + " [[Fichier:Icone.png|x10px]] [[Fichier:Petit.png|20px]] [[Fichier:Petit.png]]"
            + "\n<gallery>\nFichier:Livre.pdf|page=3\nFichier:Petit.png|10px\n</gallery>";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  @DisplayName("should report images whose width reaches the minimum size")
  @Test
  void reportImagesFromMinimumSize() {
    // GIVEN
    final String first = "[[Fichier:Paris.jpg|64px]]";
    final String second = "[[Fichier:Paris.jpg|64x10px]]";
    final String text = first + " " + second;

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, second, first));
  }

  @DisplayName("should read the minimum size from the legacy properties")
  @Test
  void minSizeFromProperties() {
    // GIVEN
    givenConfiguration(Map.of("error_523_min_size_frwiki", "20"));
    final String first = "[[Fichier:Icone.png|20px]]";
    final String second = "[[Fichier:Icone.png|20px]]";
    final String text = first + " " + second + " [[Fichier:Mini.png|19px]] [[Fichier:Mini.png]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, first.length() + 1, second, first));
  }

  @DisplayName("should read the minimum size from YAML, replacing the legacy properties")
  @Test
  void minSizeFromYaml() {
    // GIVEN
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI,
        CheckWikiConfiguration.of(
                Map.of("error_523_prio_frwiki", "3", "error_523_min_size_frwiki", "200"),
                Map.of(),
                "frwiki")
            .withParameters(Map.of(ALGORITHM, CheckAlgorithmParameters.parse("min_size: 100"))));
    final String first = "[[Fichier:Paris.jpg|100px]]";
    final String second = "[[Fichier:Paris.jpg|150px]]";
    final String text = first + " " + second + " [[Fichier:Lyon.jpg|99px]] [[Fichier:Lyon.jpg]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).containsExactly(error(text, second, first));
  }

  @DisplayName("should use the default minimum size when the parameter is not a number")
  @Test
  void invalidMinSize() {
    // GIVEN
    givenConfiguration(Map.of("error_523_min_size_frwiki", "big"));
    final String text = "[[Fichier:Icone.png|63px]] [[Fichier:Icone.png|63px]]";

    // WHEN
    final List<CheckError> errors = analyze(text);

    // THEN
    Assertions.assertThat(errors).isEmpty();
  }

  private List<CheckError> analyze(final String text) {
    return algorithm.analyze(PageAnalysisTestFactory.createPageAnalysis("Paris", text));
  }

  private void givenConfiguration(final Map<String, String> properties) {
    checkWikiRepository.setConfiguration(
        PageAnalysisTestFactory.WIKI, CheckWikiConfiguration.of(properties, Map.of(), "frwiki"));
  }

  private static CheckError error(final String text, final String image, final String first) {
    return error(text, text.lastIndexOf(image), image, first);
  }

  private static CheckError error(
      final String text, final int begin, final String image, final String first) {
    final int firstBegin = text.indexOf(first);
    return new CheckError(
        ALGORITHM,
        begin,
        begin + image.length(),
        CheckErrorStatus.ERROR,
        List.of(),
        List.of(new RelatedArea(firstBegin, firstBegin + first.length(), "First image")));
  }
}
