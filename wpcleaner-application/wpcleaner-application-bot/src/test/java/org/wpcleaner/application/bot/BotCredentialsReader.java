package org.wpcleaner.application.bot;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.stream.Stream;
import org.springframework.boot.test.context.TestComponent;
import org.wpcleaner.api.api.Credential;
import org.wpcleaner.api.api.CredentialsReader;
import org.wpcleaner.api.api.query.meta.siteinfo.Namespace;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.wiki.definition.WikiDefinition;
import org.wpcleaner.api.wiki.definition.WikipediaDefinitions;
import org.wpcleaner.application.base.ApplicationLogin;

@TestComponent
public final class BotCredentialsReader implements CredentialsReader {

  public static final WikiDefinition WIKI = WikipediaDefinitions.FR;
  public static final String USERNAME = "Bot";
  public static final List<Namespace> NAMESPACES =
      Stream.concat(
              ApplicationLogin.USER_NAMESPACES.stream(),
              Stream.of(
                  new Namespace(
                      "Category",
                      "first-letter",
                      false,
                      CommonNamespaces.CATEGORY.id,
                      "Catégorie",
                      "Catégorie",
                      true)))
          .toList();

  @Override
  public List<Credential> getCredentials() {
    return List.of(new Credential(USERNAME, ApplicationLogin.PASSWORD, WIKI));
  }
}
