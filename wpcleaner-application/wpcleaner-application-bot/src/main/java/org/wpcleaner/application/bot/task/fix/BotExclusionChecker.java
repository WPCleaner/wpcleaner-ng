package org.wpcleaner.application.bot.task.fix;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.wpcleaner.api.analysis.PageAnalysis;
import org.wpcleaner.api.analysis.template.TemplateElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;

@Service
public class BotExclusionChecker {

  private static final String NOBOTS_TEMPLATE = "nobots";
  private static final String BOTS_TEMPLATE = "bots";
  private static final String ALLOW_PARAMETER = "allow";
  private static final String DENY_PARAMETER = "deny";
  private static final String ALL_BOTS = "all";
  private static final String BOT_PASSWORD_SEPARATOR = "@";
  private static final Pattern BOTS_SEPARATOR = Pattern.compile(",");

  public boolean isExcluded(final PageAnalysis analysis, final String username) {
    final String botName = botName(username);
    return analysis.getTemplates().stream().anyMatch(template -> excludes(template, botName));
  }

  private static boolean excludes(final TemplateElement template, final String botName) {
    final String name = template.title().text().toLowerCase(Locale.ROOT);
    if (NOBOTS_TEMPLATE.equals(name)) {
      return true;
    }
    if (!BOTS_TEMPLATE.equals(name)) {
      return false;
    }
    final boolean denied =
        parameter(template, DENY_PARAMETER)
            .filter(bots -> lists(bots, ALL_BOTS) || lists(bots, botName))
            .isPresent();
    final boolean notAllowed =
        parameter(template, ALLOW_PARAMETER)
            .filter(bots -> !lists(bots, ALL_BOTS) && !lists(bots, botName))
            .isPresent();
    return denied || notAllowed;
  }

  private static Optional<String> parameter(final TemplateElement template, final String name) {
    return template.parameters().stream()
        .filter(parameter -> name.equals(parameter.name()))
        .map(TemplateParameter::value)
        .findFirst();
  }

  private static boolean lists(final String bots, final String botName) {
    return Arrays.stream(BOTS_SEPARATOR.split(bots))
        .map(String::trim)
        .anyMatch(bot -> bot.equalsIgnoreCase(botName));
  }

  private static String botName(final String username) {
    final int separator = username.indexOf(BOT_PASSWORD_SEPARATOR);
    return separator < 0 ? username : username.substring(0, separator);
  }
}
