package org.wpcleaner.application.bot;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.nio.file.Path;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BotArgumentsTest {

  private static final Path HOME_FOLDER = Path.of(System.getProperty("user.home"));

  @DisplayName("should replace a leading ~ in the folders with the home folder")
  @Test
  void parseFoldersInHomeFolder() {
    // WHEN
    final BotArguments arguments =
        BotArguments.parse(
            "--wiki=fr",
            "--script=check.yaml",
            "--content-folder=~/dumps/current",
            "--output-folder=~");

    // THEN
    Assertions.assertThat(arguments.contentFolder())
        .isEqualTo(HOME_FOLDER.resolve("dumps/current"));
    Assertions.assertThat(arguments.outputFolder()).isEqualTo(HOME_FOLDER);
  }

  @DisplayName("should keep a ~ that does not start the folder or is followed by a user name")
  @Test
  void parseFoldersWithTilde() {
    // WHEN
    final BotArguments arguments =
        BotArguments.parse(
            "--wiki=fr",
            "--script=check.yaml",
            "--content-folder=dumps/~/current",
            "--output-folder=~other/output");

    // THEN
    Assertions.assertThat(arguments.contentFolder()).isEqualTo(Path.of("dumps/~/current"));
    Assertions.assertThat(arguments.outputFolder()).isEqualTo(Path.of("~other/output"));
  }
}
