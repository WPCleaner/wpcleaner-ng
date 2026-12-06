package org.wpcleaner.lib.check.algorithm.identifier.isbn;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;

@Component
class IsbnRanges {

  private static final String RESOURCE = "isbn-ranges.txt";
  private static final String COMMENT = "#";
  private static final String FIELD_SEPARATOR = "\t";
  private static final String EAN_PREFIX = "prefix";
  private static final String REGISTRATION_GROUP = "group";
  private static final String RULE = "rule";
  private static final String ISBN_10_EAN_PREFIX = "978";

  private final List<IsbnRange> eanPrefixes;
  private final List<IsbnRange> registrationGroups;

  IsbnRanges() {
    final Map<String, List<IsbnRange>> ranges = load();
    this.eanPrefixes = ranges.getOrDefault(EAN_PREFIX, List.of());
    this.registrationGroups = ranges.getOrDefault(REGISTRATION_GROUP, List.of());
  }

  boolean isInAssignedRange(final String isbn13) {
    return findStatus(isbn13, eanPrefixes) == IsbnRangeStatus.ASSIGNED
        && findStatus(isbn13, registrationGroups) == IsbnRangeStatus.ASSIGNED;
  }

  IsbnRangeStatus findIsbn10Status(final String isbn10) {
    return findIsbn13Status(ISBN_10_EAN_PREFIX + isbn10);
  }

  IsbnRangeStatus findIsbn13Status(final String isbn13) {
    return findStatus(isbn13, registrationGroups);
  }

  private static IsbnRangeStatus findStatus(final String isbn13, final List<IsbnRange> ranges) {
    return ranges.stream()
        .filter(range -> range.matches(isbn13))
        .findFirst()
        .flatMap(range -> range.findRule(isbn13))
        .map(rule -> rule.isReserved() ? IsbnRangeStatus.RESERVED : IsbnRangeStatus.ASSIGNED)
        .orElse(IsbnRangeStatus.UNKNOWN);
  }

  private static Map<String, List<IsbnRange>> load() {
    try (InputStream stream =
            Objects.requireNonNull(
                IsbnRanges.class.getResourceAsStream(RESOURCE), RESOURCE + " is missing");
        BufferedReader reader =
            new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
      final List<List<String>> lines =
          reader
              .lines()
              .filter(line -> !line.isBlank() && !line.startsWith(COMMENT))
              .map(line -> List.of(line.split(FIELD_SEPARATOR, -1)))
              .toList();
      final List<Integer> rangeLines =
          IntStream.range(0, lines.size())
              .filter(index -> !RULE.equals(lines.get(index).getFirst()))
              .boxed()
              .toList();
      return IntStream.range(0, rangeLines.size())
          .boxed()
          .collect(
              Collectors.groupingBy(
                  position -> lines.get(rangeLines.get(position)).getFirst(),
                  Collectors.mapping(
                      position ->
                          createRange(
                              lines,
                              rangeLines.get(position),
                              position + 1 < rangeLines.size()
                                  ? rangeLines.get(position + 1)
                                  : lines.size()),
                      Collectors.toUnmodifiableList())));
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static IsbnRange createRange(
      final List<List<String>> lines, final int rangeLine, final int nextRangeLine) {
    final List<String> range = lines.get(rangeLine);
    return new IsbnRange(
        range.get(1),
        range.get(2),
        lines.subList(rangeLine + 1, nextRangeLine).stream()
            .map(rule -> new IsbnRangeRule(rule.get(1), rule.get(2), Integer.parseInt(rule.get(3))))
            .toList());
  }
}
