package org.wpcleaner.application.bot.script;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.wpcleaner.application.bot.BotSpringBootTest;

@BotSpringBootTest
class BotScriptReaderTest {

  @Autowired private BotScriptReader reader;

  @TempDir private Path folder;

  @DisplayName("should read the tasks of a script with their algorithms and namespaces")
  @Test
  void readScript() throws IOException {
    // GIVEN
    final Path file =
        givenScript(
            """
            # Comments are allowed
            tasks:
              - type: processContentCurrent
                report:
                  - 17
                  - algorithm: 48
                    namespaces: [0, 104]
              - type: processContentCurrent
                namespaces: [0, 14]
                report: [64]
            """);

    // WHEN
    final BotScript script = reader.read(file);

    // THEN
    Assertions.assertThat(script.tasks())
        .containsExactly(
            new ProcessContentCurrentTask(
                Set.of(0),
                List.of(ReportedAlgorithm.of(17), ReportedAlgorithm.of(48, Set.of(0, 104)))),
            new ProcessContentCurrentTask(Set.of(0, 14), List.of(ReportedAlgorithm.of(64))));
  }

  @DisplayName("should give the namespaces of each algorithm, defaulting to the task ones")
  @Test
  void namespaces() throws IOException {
    // GIVEN
    final Path file =
        givenScript(
            """
            tasks:
              - type: processContentCurrent
                namespaces: [0, 14]
                report: [17, {algorithm: 48, namespaces: [104]}]
            """);
    final ProcessContentCurrentTask task =
        (ProcessContentCurrentTask) reader.read(file).tasks().getFirst();

    // WHEN
    final List<Set<Integer>> namespaces = task.report().stream().map(task::namespaces).toList();

    // THEN
    Assertions.assertThat(namespaces).containsExactly(Set.of(0, 14), Set.of(104));
    Assertions.assertThat(task.algorithms()).containsExactlyInAnyOrder(17, 48);
  }

  @DisplayName("should read a fix task with its sources and default values")
  @Test
  void readFixTask() throws IOException {
    // GIVEN
    final Path file =
        givenScript(
            """
            tasks:
              - type: fix
                comment: Corrections
                sources:
                  - type: localFiles
                    files: [lists/*.txt]
                  - type: checkWiki
                    algorithms: [48]
                  - type: wikiPages
                    pages: [Projet:Liste]
                  - type: categoryMembers
                    categories: [Catégorie:Ville]
                  - type: lint
                    category: missing-end-tag
                    maxErrors: 500
                  - type: abuseFilter
                    abuseFilter: 241
                  - type: abuseFilter
                    abuseFilter: 3
                    maxEntries: 20
                changes:
                  algorithms: [17]
            """);

    // WHEN
    final BotScript script = reader.read(file);

    // THEN
    Assertions.assertThat(script.tasks())
        .containsExactly(
            new FixTask(
                null,
                List.of(
                    new LocalFilesSource(List.of("lists/*.txt")),
                    new CheckWikiSource(List.of(48)),
                    new WikiPagesSource(List.of("Projet:Liste")),
                    new CategoryMembersSource(
                        List.of("Catégorie:Ville"), CategoryMembersSource.DIRECT_MEMBERS),
                    new LintSource("missing-end-tag", 500),
                    new AbuseFilterSource(241, AbuseFilterSource.DEFAULT_MAX_ENTRIES),
                    new AbuseFilterSource(3, 20)),
                new FixChanges(List.of(17), List.of(), true),
                "Corrections",
                false));
    Assertions.assertThat(script.algorithms()).containsExactlyInAnyOrder(17, 48);
  }

  @DisplayName("should read an additional algorithms task")
  @Test
  void readAdditionalAlgorithmsTask() throws IOException {
    // GIVEN
    final Path file =
        givenScript(
            """
            tasks:
              - type: additionalAlgorithms
                algorithms: [64, 566]
            """);

    // WHEN
    final BotScript script = reader.read(file);

    // THEN
    Assertions.assertThat(script.tasks())
        .containsExactly(new AdditionalAlgorithmsTask(Set.of(64, 566)));
    Assertions.assertThat(script.algorithms()).containsExactlyInAnyOrder(64, 566);
  }

  @DisplayName("should reject additional algorithms tasks with unknown algorithms")
  @Test
  void readAdditionalAlgorithmsTaskWithUnknownAlgorithm() throws IOException {
    // GIVEN
    final Path file =
        givenScript(
            """
            tasks:
              - type: additionalAlgorithms
                algorithms: [64, 999]
            """);

    // WHEN / THEN
    Assertions.assertThatThrownBy(() -> reader.read(file))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("[999]");
  }

  @DisplayName("should reject fix tasks listing pages of algorithms without list on Check Wiki")
  @Test
  void readFixTaskWithoutCheckWikiList() throws IOException {
    // GIVEN
    final Path file =
        givenScript(
            """
            tasks:
              - type: fix
                comment: Corrections
                sources:
                  - type: checkWiki
                    algorithms: [566]
                changes:
                  algorithms: [566]
            """);

    // WHEN / THEN
    Assertions.assertThatThrownBy(() -> reader.read(file))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("[566]");
  }

  @DisplayName("should reject fix tasks without changes")
  @Test
  void readFixTaskWithoutChanges() throws IOException {
    // GIVEN
    final Path file =
        givenScript(
            """
            tasks:
              - type: fix
                comment: Corrections
                sources: []
            """);

    // WHEN / THEN
    Assertions.assertThatThrownBy(() -> reader.read(file)).isInstanceOf(IOException.class);
  }

  @DisplayName("should reject scripts with an unknown type of task")
  @Test
  void readUnknownTask() throws IOException {
    // GIVEN
    final Path file =
        givenScript(
            """
            tasks:
              - type: unknownTask
            """);

    // WHEN / THEN
    Assertions.assertThatThrownBy(() -> reader.read(file)).isInstanceOf(IOException.class);
  }

  @DisplayName("should reject scripts without tasks")
  @Test
  void readWithoutTasks() throws IOException {
    // GIVEN
    final Path file = givenScript("other: 1\n");

    // WHEN / THEN
    Assertions.assertThatThrownBy(() -> reader.read(file)).isInstanceOf(IOException.class);
  }

  private Path givenScript(final String content) throws IOException {
    final Path file = folder.resolve("script.yaml");
    Files.writeString(file, content, StandardCharsets.UTF_8);
    return file;
  }
}
