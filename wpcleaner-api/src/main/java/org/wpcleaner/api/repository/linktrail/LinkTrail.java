package org.wpcleaner.api.repository.linktrail;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public record LinkTrail(Pattern pattern) {

  public static final LinkTrail LETTERS = new LinkTrail(Pattern.compile("(\\p{L}+)"));
  public static final LinkTrail NONE = new LinkTrail(Pattern.compile("()"));

  private static final Pattern PHP_REGEX =
      Pattern.compile("/(?<body>.*)/(?<modifiers>[a-zA-Z]*)", Pattern.DOTALL);
  private static final String REMAINING_TEXT = "(.*)$";
  private static final char CASE_INSENSITIVE_MODIFIER = 'i';
  private static final int TRAIL_GROUP = 1;

  public static Optional<LinkTrail> fromPhpRegex(final String phpRegex) {
    final Matcher matcher = PHP_REGEX.matcher(phpRegex);
    if (!matcher.matches()) {
      return Optional.empty();
    }
    final String body = matcher.group("body");
    final String trailBody =
        body.endsWith(REMAINING_TEXT)
            ? body.substring(0, body.length() - REMAINING_TEXT.length())
            : body;
    final int flags =
        matcher.group("modifiers").indexOf(CASE_INSENSITIVE_MODIFIER) >= 0
            ? Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
            : 0;
    try {
      final Pattern pattern = Pattern.compile(trailBody, flags);
      return pattern.matcher("").groupCount() >= TRAIL_GROUP
          ? Optional.of(new LinkTrail(pattern))
          : Optional.empty();
    } catch (final PatternSyntaxException e) {
      return Optional.empty();
    }
  }

  public int end(final String text, final int from) {
    final Matcher matcher = pattern.matcher(text).region(from, text.length());
    if (!matcher.lookingAt() || matcher.group(TRAIL_GROUP) == null) {
      return from;
    }
    return matcher.end(TRAIL_GROUP);
  }

  public boolean isWholeTrail(final String trail) {
    return end(trail, 0) == trail.length();
  }
}
