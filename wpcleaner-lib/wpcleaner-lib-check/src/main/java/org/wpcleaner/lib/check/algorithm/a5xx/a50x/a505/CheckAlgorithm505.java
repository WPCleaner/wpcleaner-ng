package org.wpcleaner.lib.check.algorithm.a5xx.a50x.a505;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm505 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 505;
  private static final String IMAGE_ALTERNATIVE_DESCRIPTION = "img_alt";

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return analysis.getImages().stream()
        .filter(CheckAlgorithm505::hasNoAlternativeDescription)
        .map(image -> new CheckError(ALGORITHM_NUMBER, image.begin(), image.end(), List.of()))
        .toList();
  }

  private static boolean hasNoAlternativeDescription(final ImageElement image) {
    return image
        .findParameter(IMAGE_ALTERNATIVE_DESCRIPTION)
        .map(ImageParameter::argument)
        .map(String::isBlank)
        .orElse(true);
  }
}
