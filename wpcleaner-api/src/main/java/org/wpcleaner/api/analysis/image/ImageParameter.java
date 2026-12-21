package org.wpcleaner.api.analysis.image;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

public record ImageParameter(
    int begin, int end, String value, @Nullable String magicWord, @Nullable String argument) {

  public static final String ALT = "img_alt";
  public static final String BASELINE = "img_baseline";
  public static final String BORDER = "img_border";
  public static final String BOTTOM = "img_bottom";
  public static final String CENTER = "img_center";
  public static final String CLASS = "img_class";
  public static final String FRAMED = "img_framed";
  public static final String FRAMELESS = "img_frameless";
  public static final String LANG = "img_lang";
  public static final String LEFT = "img_left";
  public static final String LINK = "img_link";
  public static final String LOSSY = "img_lossy";
  public static final String MANUAL_THUMB = "img_manualthumb";
  public static final String MIDDLE = "img_middle";
  public static final String NONE = "img_none";
  public static final String PAGE = "img_page";
  public static final String RIGHT = "img_right";
  public static final String SUB = "img_sub";
  public static final String SUPER = "img_super";
  public static final String TEXT_BOTTOM = "img_text_bottom";
  public static final String TEXT_TOP = "img_text_top";
  public static final String THUMBNAIL = "img_thumbnail";
  public static final String TOP = "img_top";
  public static final String UPRIGHT = "img_upright";
  public static final String WIDTH = "img_width";

  public static Optional<ImageParameter> findCaption(final List<ImageParameter> parameters) {
    return parameters.reversed().stream()
        .filter(parameter -> parameter.magicWord() == null)
        .findFirst();
  }

  public static Optional<ImageParameter> findParameter(
      final List<ImageParameter> parameters, final String magicWord) {
    return parameters.reversed().stream()
        .filter(parameter -> magicWord.equals(parameter.magicWord()))
        .findFirst();
  }
}
