package org.wpcleaner.application.gui;

/*
 * SPDX-FileCopyrightText: © 2024 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.wpcleaner.api.settings.SettingsPersistence;
import org.wpcleaner.application.gui.core.factory.LoginWindowFactory;

@SpringBootApplication(scanBasePackages = "org.wpcleaner")
@ComponentScan(
    basePackages = "org.wpcleaner",
    excludeFilters = {
      @ComponentScan.Filter(
          type = FilterType.REGEX,
          pattern = "org\\.wpcleaner\\.application\\.gui\\.javafx\\..*")
    })
public class WPCleaner {

  private static final Logger LOGGER =
      LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

  static void main(final String... args) {
    if (needsRelaunch()) {
      relaunch(args);
      return;
    }
    startApplication(args);
  }

  private static void startApplication(final String... args) {
    try (ConfigurableApplicationContext ctx =
        new SpringApplicationBuilder(WPCleaner.class)
            .web(WebApplicationType.NONE)
            .headless(false)
            .run(args)) {
      final LoginWindowFactory loginWindowFactory = ctx.getBean(LoginWindowFactory.class);
      loginWindowFactory.displayLoginWindow();
      loginWindowFactory.waitForExit();
    }
  }

  private static boolean needsRelaunch() {
    final List<String> inputArgs = ManagementFactory.getRuntimeMXBean().getInputArguments();
    boolean hasNativeAccess = false;
    boolean hasUnsafeMemory = false;
    for (final String arg : inputArgs) {
      if (arg.contains("enable-native-access")) {
        hasNativeAccess = true;
      }
      if (arg.contains("sun-misc-unsafe-memory-access")) {
        hasUnsafeMemory = true;
      }
    }
    return !hasNativeAccess || !hasUnsafeMemory;
  }

  // The relaunched JVM runs the application: this JVM only forwards its exit code
  @SuppressWarnings("PMD.DoNotTerminateVM")
  private static void relaunch(final String... args) {
    final String javaExe =
        ProcessHandle.current()
            .info()
            .command()
            .orElseGet(() -> System.getProperty("java.home") + "/bin/java");
    final String classPath = System.getProperty("java.class.path");

    final List<String> command = createCommand(javaExe, classPath);

    command.addAll(Arrays.asList(args));

    final Process process;
    try {
      process = new ProcessBuilder(command).inheritIO().start();
    } catch (final IOException e) {
      LOGGER.warn("Unable to relaunch the application, starting it in the current JVM", e);
      startApplication(args);
      return;
    }
    try {
      System.exit(process.waitFor());
    } catch (final InterruptedException _) {
      Thread.currentThread().interrupt();
    }
  }

  private static List<String> createCommand(
      final String javaExe, @Nullable final String classPath) {
    final List<String> command = new ArrayList<>();
    command.add(javaExe);
    if (classPath != null && classPath.endsWith(".jar")) {
      command.add("--enable-native-access=ALL-UNNAMED");
    } else {
      command.add("--enable-native-access=ALL-UNNAMED,javafx.graphics");
    }
    command.add("--sun-misc-unsafe-memory-access=allow");
    final String wpcleanerHome = System.getProperty(SettingsPersistence.HOME_PROPERTY);
    if (wpcleanerHome != null) {
      command.add("-D%s=%s".formatted(SettingsPersistence.HOME_PROPERTY, wpcleanerHome));
    }

    if (classPath != null && classPath.endsWith(".jar")) {
      command.add("-jar");
      command.add(classPath);
    } else {
      command.add("-cp");
      command.add(classPath != null ? classPath : "");
      command.add(WPCleaner.class.getName());
    }
    return command;
  }
}
