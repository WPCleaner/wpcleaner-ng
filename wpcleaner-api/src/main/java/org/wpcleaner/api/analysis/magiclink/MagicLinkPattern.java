package org.wpcleaner.api.analysis.magiclink;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.wpcleaner.api.repository.protocol.Protocol;

public record MagicLinkPattern(
    Pattern pattern,
    List<Protocol> protocols,
    Map<Integer, List<ProtocolAnchor>> protocolsByAnchor) {

  private static final String RELATIVE_PROTOCOL = "//";
  private static final String NO_MATCH = "(?!)";
  private static final String URL_CHARACTER = "[^\\]\\[<>\"\\x00-\\x20\\x7F\\p{Zs}\\x{FFFD}]";
  private static final String ADDRESS = "(?:[0-9.]+|\\[(?i:[0-9a-f:.]+)\\]|" + URL_CHARACTER + ")";
  private static final String SPACE = "(?:[\\x20\\t]|&nbsp;|&#0*160;|&#[Xx]0*[Aa]0;|\\p{Zs})";
  private static final String SPACES = "(?>" + SPACE + "+)";
  private static final String SPACE_OR_DASH = "(?:-|" + SPACE + ")";
  private static final String MAGIC_LINK =
      "(?:(RFC|PMID)"
          + SPACES
          + "([0-9]+)\\b|(ISBN)"
          + SPACES
          + "((?:97[89]"
          + SPACE_OR_DASH
          + "?)?(?:[0-9]"
          + SPACE_OR_DASH
          + "?){9}[0-9Xx]\\b))";
  private static final String MAGIC_LINK_FIRST_LETTERS = "RPI";
  private static final List<String> MAGIC_LINK_NAMES = List.of("RFC", "PMID", "ISBN");
  private static final int PROTOCOL_SEPARATOR = ':';

  public MagicLinkPattern {
    protocols = List.copyOf(protocols);
    protocolsByAnchor = Map.copyOf(protocolsByAnchor);
  }

  public static MagicLinkPattern of(final List<Protocol> allProtocols) {
    final List<Protocol> protocols =
        allProtocols.stream()
            .filter(protocol -> !RELATIVE_PROTOCOL.equals(protocol.value()))
            .toList();
    return new MagicLinkPattern(
        Pattern.compile(
            "(?=["
                + createFirstLetters(protocols)
                + "])\\b(?:("
                + createUrlPattern(protocols)
                + ")|"
                + MAGIC_LINK
                + ")"),
        protocols,
        protocols.stream()
            .map(Protocol::value)
            .flatMap(ProtocolAnchor::of)
            .collect(
                Collectors.groupingBy(ProtocolAnchor::character, Collectors.toUnmodifiableList())));
  }

  public int[] findPossibleBegins(final String text) {
    final IntStream.Builder begins = IntStream.builder();
    for (final String name : MAGIC_LINK_NAMES) {
      for (int begin = text.indexOf(name); begin >= 0; begin = text.indexOf(name, begin + 1)) {
        begins.add(begin);
      }
    }
    protocolsByAnchor.forEach(
        (character, anchors) -> {
          for (int index = text.indexOf(character);
              index >= 0;
              index = text.indexOf(character, index + 1)) {
            for (final ProtocolAnchor anchor : anchors) {
              anchor.findBegin(text, index).ifPresent(begins::add);
            }
          }
        });
    return begins.build().sorted().distinct().toArray();
  }

  private static String createFirstLetters(final List<Protocol> protocols) {
    return Stream.concat(
            protocols.stream().map(Protocol::value), Stream.of(MAGIC_LINK_FIRST_LETTERS.split("")))
        .mapToInt(value -> value.codePointAt(0))
        .flatMap(
            firstLetter ->
                IntStream.of(
                    firstLetter,
                    Character.toLowerCase(firstLetter),
                    Character.toUpperCase(firstLetter)))
        .distinct()
        .mapToObj(firstLetter -> "\\x{" + Integer.toHexString(firstLetter) + "}")
        .collect(Collectors.joining());
  }

  private static String createUrlPattern(final List<Protocol> protocols) {
    if (protocols.isEmpty()) {
      return NO_MATCH;
    }
    return "(?i:"
        + protocols.stream()
            .map(protocol -> Pattern.quote(protocol.value()))
            .collect(Collectors.joining("|"))
        + ")"
        + ADDRESS
        + URL_CHARACTER
        + "*";
  }

  public record ProtocolAnchor(String protocol, int offset, int character) {

    private static Stream<ProtocolAnchor> of(final String protocol) {
      final int separator = protocol.indexOf(PROTOCOL_SEPARATOR);
      if (separator >= 0) {
        return Stream.of(new ProtocolAnchor(protocol, separator, PROTOCOL_SEPARATOR));
      }
      final int firstLetter = protocol.codePointAt(0);
      return IntStream.of(
              firstLetter, Character.toLowerCase(firstLetter), Character.toUpperCase(firstLetter))
          .distinct()
          .mapToObj(character -> new ProtocolAnchor(protocol, 0, character));
    }

    private OptionalInt findBegin(final String text, final int index) {
      final int begin = index - offset;
      return begin >= 0 && text.regionMatches(true, begin, protocol, 0, protocol.length())
          ? OptionalInt.of(begin)
          : OptionalInt.empty();
    }
  }
}
