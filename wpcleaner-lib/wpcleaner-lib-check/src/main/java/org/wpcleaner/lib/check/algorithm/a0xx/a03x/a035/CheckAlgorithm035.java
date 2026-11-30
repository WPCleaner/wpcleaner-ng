package org.wpcleaner.lib.check.algorithm.a0xx.a03x.a035;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.springframework.stereotype.Component;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.gallery.GalleryElement;
import org.wpcleaner.api.analysis.gallery.GalleryImage;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.lib.check.CheckAlgorithm;
import org.wpcleaner.lib.check.CheckError;

@Component
public class CheckAlgorithm035 implements CheckAlgorithm {

  private static final int ALGORITHM_NUMBER = 35;
  private static final char EXTENSION_SEPARATOR = '.';

  @Override
  public int number() {
    return ALGORITHM_NUMBER;
  }

  @Override
  public List<CheckError> analyze(final PageAnalysis analysis) {
    return analysis.getGalleries().stream()
        .map(GalleryElement::images)
        .flatMap(List::stream)
        .filter(CheckAlgorithm035::hasNoCaption)
        .filter(CheckAlgorithm035::isFileWithExtension)
        .map(image -> new CheckError(ALGORITHM_NUMBER, image.begin(), image.end(), List.of()))
        .toList();
  }

  private static boolean hasNoCaption(final GalleryImage image) {
    return image.findCaption().map(ImageParameter::value).map(String::isBlank).orElse(true);
  }

  private static boolean isFileWithExtension(final GalleryImage image) {
    final PageTitle title = image.title();
    return title != null
        && title.namespace() == CommonNamespaces.FILE.id
        && title.text().lastIndexOf(EXTENSION_SEPARATOR) > 0;
  }
}
