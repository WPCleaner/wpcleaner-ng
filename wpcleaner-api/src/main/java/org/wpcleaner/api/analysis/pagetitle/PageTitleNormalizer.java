package org.wpcleaner.api.analysis.pagetitle;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.web.util.HtmlUtils;
import org.wpcleaner.api.repository.CaseType;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.Namespace;

public final class PageTitleNormalizer {

  public static final Pattern INVALID_CHARACTERS = Pattern.compile("[<>\\[\\]{}|\\p{Cntrl}]");
  private static final String INVALID_PRINTABLE_CHARACTERS = "<>[]{}|";
  private static final char FIRST_PRINTABLE_CHARACTER = ' ';
  private static final char DELETE_CHARACTER = '\u007F';
  private static final char SPACE = ' ';
  private static final String TEMPLATE_START = "{{";
  private static final char FRAGMENT = '#';
  private static final char CHARACTER_REFERENCE = '&';
  private static final char NAMESPACE_SEPARATOR = ':';

  private final Map<Integer, CaseType> caseTypesByNamespace;
  private final Map<String, Namespace> namespacesByLowerCaseName;

  public PageTitleNormalizer(final List<Namespace> namespaces) {
    this.caseTypesByNamespace = mapCaseTypesByNamespace(namespaces);
    this.namespacesByLowerCaseName = mapNamespacesByLowerCaseName(namespaces);
  }

  private static Map<Integer, CaseType> mapCaseTypesByNamespace(final List<Namespace> namespaces) {
    final Map<Integer, CaseType> caseTypes = new HashMap<>();
    namespaces.forEach(namespace -> caseTypes.putIfAbsent(namespace.id(), namespace.caseType()));
    return Map.copyOf(caseTypes);
  }

  private static Map<String, Namespace> mapNamespacesByLowerCaseName(
      final List<Namespace> namespaces) {
    final Map<String, Namespace> namespacesByName = new HashMap<>();
    namespaces.stream()
        .filter(namespace -> namespace.id() != CommonNamespaces.MAIN.id)
        .forEach(
            namespace ->
                Stream.concat(
                        Stream.of(namespace.canonical(), namespace.name()),
                        namespace.aliases().stream())
                    .map(PageTitleNormalizer::normalizeSpaces)
                    .map(value -> value.toLowerCase(Locale.ROOT))
                    .forEach(value -> namespacesByName.putIfAbsent(value, namespace)));
    return Map.copyOf(namespacesByName);
  }

  public Optional<PageTitle> normalize(final String name, final int defaultNamespace) {
    String text = normalizeSpaces(removeFragment(name));
    if (hasInvalidCharacters(text)) {
      return Optional.empty();
    }
    int namespace = defaultNamespace;
    if (!text.isEmpty() && text.charAt(0) == NAMESPACE_SEPARATOR) {
      namespace = CommonNamespaces.MAIN.id;
      text = normalizeSpaces(text.substring(1));
    }
    final int separator = text.indexOf(NAMESPACE_SEPARATOR);
    if (separator > 0) {
      final Optional<Namespace> prefixNamespace =
          findNamespace(normalizeSpaces(text.substring(0, separator)));
      if (prefixNamespace.isPresent()) {
        namespace = prefixNamespace.get().id();
        text = normalizeSpaces(text.substring(separator + 1));
      }
    }
    if (text.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(new PageTitle(namespace, findCaseType(namespace).normalize(text)));
  }

  public static String removeFragment(final String name) {
    final String decodedName =
        name.indexOf(CHARACTER_REFERENCE) < 0 ? name : HtmlUtils.htmlUnescape(name);
    final int fragment = decodedName.indexOf(FRAGMENT);
    return fragment < 0 ? decodedName : decodedName.substring(0, fragment);
  }

  private static boolean hasInvalidCharacters(final String text) {
    if (text.contains(TEMPLATE_START)) {
      return false;
    }
    for (int index = 0; index < text.length(); index++) {
      if (isInvalidCharacter(text.charAt(index))) {
        return true;
      }
    }
    return false;
  }

  private static boolean isInvalidCharacter(final char character) {
    return character < FIRST_PRINTABLE_CHARACTER
        || character == DELETE_CHARACTER
        || INVALID_PRINTABLE_CHARACTERS.indexOf(character) >= 0;
  }

  private Optional<Namespace> findNamespace(final String prefix) {
    return Optional.ofNullable(namespacesByLowerCaseName.get(prefix.toLowerCase(Locale.ROOT)));
  }

  private CaseType findCaseType(final int namespace) {
    return caseTypesByNamespace.getOrDefault(namespace, CaseType.FIRST_LETTER);
  }

  public Optional<PageTitle> normalizeTemplateTitle(final String name) {
    return normalize(name, CommonNamespaces.TEMPLATE.id);
  }

  public Set<PageTitle> normalizeTemplateTitles(final Collection<String> names) {
    return names.stream()
        .flatMap(name -> normalizeTemplateTitle(name).stream())
        .collect(Collectors.toUnmodifiableSet());
  }

  public static String normalizeSpaces(final String value) {
    if (!hasSpacesToReplace(value)) {
      return value.strip();
    }
    final StringBuilder normalized = new StringBuilder(value.length());
    boolean previousSpace = false;
    for (int index = 0; index < value.length(); index++) {
      final char character = value.charAt(index);
      final boolean space = isSpace(character);
      if (space) {
        if (!previousSpace) {
          normalized.append(SPACE);
        }
      } else {
        normalized.append(character);
      }
      previousSpace = space;
    }
    return normalized.toString().strip();
  }

  private static boolean hasSpacesToReplace(final String value) {
    for (int index = 0; index < value.length(); index++) {
      final char character = value.charAt(index);
      if (character == SPACE
          ? index + 1 < value.length() && isSpace(value.charAt(index + 1))
          : isSpace(character)) {
        return true;
      }
    }
    return false;
  }

  private static boolean isSpace(final char character) {
    return character == SPACE
        || character == '_'
        || character == '\u00A0'
        || character == '\u1680'
        || character == '\u180E'
        || (character >= '\u2000' && character <= '\u200A')
        || character == '\u2028'
        || character == '\u2029'
        || character == '\u202F'
        || character == '\u205F'
        || character == '\u3000';
  }
}
