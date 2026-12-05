package org.wpcleaner.lib.check.algorithm.link;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.repository.interwiki.Interwiki;
import org.wpcleaner.api.wiki.definition.WikiDefinition;

public record ArticleUrl(String title, Map<String, String> attributes, @Nullable String fragment) {

  private static final String PROTOCOL_RELATIVE_PREFIX = "//";
  private static final List<String> PROTOCOLS =
      List.of("http://", "https://", PROTOCOL_RELATIVE_PREFIX);
  private static final String TITLE_ATTRIBUTE = "title";
  private static final List<String> REVISION_ATTRIBUTES = List.of("oldid", "diff", "curid");
  private static final char SLASH = '/';
  private static final String TITLE_PARAMETER = "$1";
  private static final char ATTRIBUTE_VALUE = '=';
  private static final char HOST_SEPARATOR = '.';
  private static final String MOBILE_HOST = ".m";
  private static final Map<String, Optional<InterwikiBase>> INTERWIKI_BASES =
      new ConcurrentHashMap<>();
  private static final Map<String, Optional<String>> INTERWIKI_HOSTS = new ConcurrentHashMap<>();

  public ArticleUrl {
    attributes = Map.copyOf(attributes);
  }

  public static Optional<ArticleUrl> of(final WikiDefinition wiki, final String url) {
    return parse(url).flatMap(uri -> of(wiki, uri));
  }

  public static Optional<ArticleUrl> of(final Interwiki interwiki, final String url) {
    return parse(url).flatMap(uri -> of(interwiki, uri));
  }

  public static Optional<ArticleUrl> of(final Interwiki interwiki, final URI uri) {
    return findBase(interwiki).flatMap(base -> base.find(uri));
  }

  public static List<String> findArticleHosts(final Interwiki interwiki) {
    return findBase(interwiki).map(InterwikiBase::hosts).orElse(List.of());
  }

  public static Optional<String> findArticleHost(final URI uri) {
    return Optional.ofNullable(uri.getHost()).map(host -> host.toLowerCase(Locale.ROOT));
  }

  private static Optional<InterwikiBase> findBase(final Interwiki interwiki) {
    return INTERWIKI_BASES.computeIfAbsent(interwiki.url(), InterwikiBase::of);
  }

  public static Optional<URI> parse(final String url) {
    return cleanUrl(url).flatMap(ArticleUrl::toUri);
  }

  public static boolean isRevisionWithoutTitle(final WikiDefinition wiki, final String url) {
    return parse(url)
        .filter(uri -> isWikiHost(wiki, uri) && wiki.indexPath().equals(uri.getPath()))
        .map(ArticleUrl::parseQuery)
        .filter(
            attributes -> Objects.requireNonNullElse(attributes.get(TITLE_ATTRIBUTE), "").isBlank())
        .filter(attributes -> REVISION_ATTRIBUTES.stream().anyMatch(attributes::containsKey))
        .isPresent();
  }

  public static Optional<String> findHost(final Interwiki interwiki) {
    return INTERWIKI_HOSTS.computeIfAbsent(
        interwiki.url(), interwikiUrl -> parse(interwikiUrl).map(URI::getHost));
  }

  public static boolean isWikiItself(final WikiDefinition wiki, final Interwiki interwiki) {
    return findHost(interwiki)
        .filter(host -> wiki.hosts().stream().anyMatch(host::equalsIgnoreCase))
        .isPresent();
  }

  public static String toViewedUrl(final String url) {
    return url.startsWith(PROTOCOL_RELATIVE_PREFIX) ? "https:" + url : url;
  }

  private record InterwikiBase(URI base, String suffix, @Nullable String mobileHost) {

    private static Optional<InterwikiBase> of(final String interwikiUrl) {
      final int parameter = interwikiUrl.indexOf(TITLE_PARAMETER);
      if (parameter < 0) {
        return Optional.empty();
      }
      final String suffix = interwikiUrl.substring(parameter + TITLE_PARAMETER.length());
      return parse(interwikiUrl.substring(0, parameter))
          .map(base -> new InterwikiBase(base, suffix, findMobileHost(base.getHost())));
    }

    private static @Nullable String findMobileHost(@Nullable final String baseHost) {
      if (baseHost == null) {
        return null;
      }
      final int firstDot = baseHost.indexOf(HOST_SEPARATOR);
      if (firstDot <= 0 || baseHost.indexOf(HOST_SEPARATOR, firstDot + 1) <= 0) {
        return null;
      }
      return baseHost.substring(0, firstDot) + MOBILE_HOST + baseHost.substring(firstDot);
    }

    private Optional<ArticleUrl> find(final URI uri) {
      final String host = uri.getHost();
      if (host == null || !isSameHost(host)) {
        return Optional.empty();
      }
      final Map<String, String> attributes = parseQuery(uri);
      final String path = Objects.requireNonNullElse(uri.getPath(), "");
      final String basePath = Objects.requireNonNullElse(base.getPath(), "");
      final Optional<String> title =
          base.getRawQuery() == null
              ? findTitleInPath(path, basePath, suffix)
              : findTitleInQuery(path, basePath, base.getRawQuery() + suffix, attributes);
      return create(title.orElse(null), attributes, uri);
    }

    private List<String> hosts() {
      return Stream.of(base.getHost(), mobileHost)
          .filter(Objects::nonNull)
          .map(host -> host.toLowerCase(Locale.ROOT))
          .toList();
    }

    private boolean isSameHost(final String host) {
      final String baseHost = base.getHost();
      return baseHost != null
          && (host.equalsIgnoreCase(baseHost)
              || (mobileHost != null && host.equalsIgnoreCase(mobileHost)));
    }
  }

  private static Optional<String> findTitleInPath(
      final String path, final String basePath, final String suffix) {
    if (path.length() < basePath.length() + suffix.length()
        || !path.startsWith(basePath)
        || !path.endsWith(suffix)) {
      return Optional.empty();
    }
    return Optional.of(path.substring(basePath.length(), path.length() - suffix.length()));
  }

  private static Optional<String> findTitleInQuery(
      final String path,
      final String basePath,
      final String baseQuery,
      final Map<String, String> attributes) {
    if (!path.equals(basePath) || baseQuery.indexOf(ATTRIBUTE_VALUE) != baseQuery.length() - 1) {
      return Optional.empty();
    }
    return Optional.ofNullable(attributes.remove(baseQuery.substring(0, baseQuery.length() - 1)));
  }

  private static Optional<String> cleanUrl(final String url) {
    final String lowerCaseUrl = url.toLowerCase(Locale.ROOT);
    return PROTOCOLS.stream()
        .filter(lowerCaseUrl::startsWith)
        .findFirst()
        .map(
            protocol -> {
              int hostBegin = protocol.length();
              while (hostBegin < url.length() && url.charAt(hostBegin) == SLASH) {
                hostBegin++;
              }
              return url.substring(0, protocol.length()) + url.substring(hostBegin);
            });
  }

  private static Optional<URI> toUri(final String url) {
    try {
      return Optional.of(new URI(url));
    } catch (final URISyntaxException _) {
      return Optional.empty();
    }
  }

  private static Optional<ArticleUrl> of(final WikiDefinition wiki, final URI uri) {
    if (!isWikiHost(wiki, uri)) {
      return Optional.empty();
    }
    final Map<String, String> attributes = parseQuery(uri);
    final String path = uri.getPath() == null ? "" : uri.getPath();
    final String articlePrefix = wiki.wikiPath() + SLASH;
    final String title;
    if (path.startsWith(articlePrefix)) {
      title = path.substring(articlePrefix.length());
    } else if (path.equals(wiki.indexPath())) {
      title = attributes.remove(TITLE_ATTRIBUTE);
    } else {
      return Optional.empty();
    }
    return create(title, attributes, uri);
  }

  private static boolean isWikiHost(final WikiDefinition wiki, final URI uri) {
    final String host = uri.getHost();
    return host != null && wiki.hosts().stream().anyMatch(host::equalsIgnoreCase);
  }

  private static Optional<ArticleUrl> create(
      @Nullable final String title, final Map<String, String> attributes, final URI uri) {
    return Optional.ofNullable(title)
        .map(ArticleUrl::normalizeTitle)
        .filter(normalizedTitle -> !normalizedTitle.isEmpty())
        .map(normalizedTitle -> new ArticleUrl(normalizedTitle, attributes, uri.getFragment()));
  }

  private static Map<String, String> parseQuery(final URI uri) {
    final Map<String, String> attributes = new LinkedHashMap<>();
    if (uri.getRawQuery() != null) {
      for (final String parameter : uri.getRawQuery().split("&", -1)) {
        final String[] parts = parameter.split("=", 2);
        attributes.put(decode(parts[0]), parts.length > 1 ? decode(parts[1]) : "");
      }
    }
    return attributes;
  }

  private static String decode(final String value) {
    return URLDecoder.decode(value, StandardCharsets.UTF_8);
  }

  private static String normalizeTitle(final String title) {
    String normalizedTitle = title.replace('_', ' ').replaceAll(" {2,}", " ").trim();
    while (!normalizedTitle.isEmpty()
        && normalizedTitle.charAt(normalizedTitle.length() - 1) == SLASH) {
      normalizedTitle = normalizedTitle.substring(0, normalizedTitle.length() - 1);
    }
    return normalizedTitle;
  }
}
