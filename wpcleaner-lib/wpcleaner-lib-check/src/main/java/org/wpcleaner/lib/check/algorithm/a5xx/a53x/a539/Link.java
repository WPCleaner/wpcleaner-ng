package org.wpcleaner.lib.check.algorithm.a5xx.a53x.a539;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.externallink.ExternalLinkElement;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.internallink.InternalLinkElement;

record Link(int begin, int end, int textBegin, int textEnd) implements Element {

  private static final int IMAGE_CLOSING_LENGTH = 2;

  static Link of(final InternalLinkElement link) {
    return new Link(
        link.begin(), link.end(), link.textBegin().orElse(link.begin()), link.textEnd());
  }

  static Link of(final ExternalLinkElement link) {
    return new Link(
        link.begin(), link.end(), link.textBegin().orElse(link.begin()), link.textEnd());
  }

  static Link of(final ImageElement image) {
    return new Link(image.begin(), image.end(), image.begin(), image.end() - IMAGE_CLOSING_LENGTH);
  }

  boolean isCrossedBy(final Element element) {
    return startsInside(element) || endsInside(element);
  }

  private boolean startsInside(final Element element) {
    return element.begin() > begin && element.begin() < end && element.end() > end;
  }

  private boolean endsInside(final Element element) {
    return element.begin() < begin && element.end() > begin && element.end() < end;
  }
}
