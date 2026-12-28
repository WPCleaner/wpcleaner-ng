package org.wpcleaner.api.analysis.wiki;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import org.wpcleaner.api.repository.protocol.Protocol;

final class KnownProtocols {

  private final List<Protocol> protocols;
  private final String firstCharacters;

  KnownProtocols(final List<Protocol> protocols) {
    this.protocols = List.copyOf(protocols);
    this.firstCharacters = createFirstCharacters(protocols);
  }

  private static String createFirstCharacters(final List<Protocol> protocols) {
    final StringBuilder firstCharacters = new StringBuilder();
    for (final Protocol protocol : protocols) {
      final char firstCharacter = protocol.value().charAt(0);
      firstCharacters
          .append(firstCharacter)
          .append(Character.toLowerCase(firstCharacter))
          .append(Character.toUpperCase(firstCharacter));
    }
    return firstCharacters.toString();
  }

  boolean isKnownProtocol(final String value, final int index) {
    if (index >= value.length() || firstCharacters.indexOf(value.charAt(index)) < 0) {
      return false;
    }
    for (final Protocol protocol : protocols) {
      if (value.regionMatches(true, index, protocol.value(), 0, protocol.value().length())) {
        return true;
      }
    }
    return false;
  }
}
