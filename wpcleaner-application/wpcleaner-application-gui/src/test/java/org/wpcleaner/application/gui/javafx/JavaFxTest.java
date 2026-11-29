package org.wpcleaner.application.gui.javafx;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToolBar;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.wpcleaner.application.gui.javafx.core.window.JavaFxWindow;

public class JavaFxTest {

  private static final long TIMEOUT_SECONDS = 15;
  private static final long POLL_MILLISECONDS = 50;

  @BeforeAll
  static void setUpClass() {
    JavaFxInitializer.initialize();
  }

  protected void runOnJavaFx(final Runnable runnable)
      throws InterruptedException, ExecutionException, TimeoutException {
    callOnJavaFx(
        () -> {
          runnable.run();
          return Boolean.TRUE;
        });
  }

  protected static void runLaterOnJavaFx(final Runnable runnable) {
    Platform.runLater(runnable);
  }

  @SuppressWarnings("PMD.AvoidCatchingGenericException")
  protected <T> T callOnJavaFx(final Supplier<T> supplier)
      throws InterruptedException, ExecutionException, TimeoutException {
    final CompletableFuture<T> future = new CompletableFuture<>();
    Platform.runLater(
        () -> {
          try {
            future.complete(supplier.get());
          } catch (final Throwable e) {
            future.completeExceptionally(e);
          }
        });
    return future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  protected <T> T waitForJavaFx(final Supplier<Optional<T>> lookup)
      throws InterruptedException, ExecutionException, TimeoutException {
    final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);
    while (System.nanoTime() < deadline) {
      final Optional<T> result = callOnJavaFx(lookup);
      if (result.isPresent()) {
        return result.get();
      }
      TimeUnit.MILLISECONDS.sleep(POLL_MILLISECONDS);
    }
    throw new TimeoutException("Nothing found on JavaFX thread");
  }

  protected static <T extends Node> T lookup(
      final JavaFxWindow<?> window, final String id, final Class<T> type) {
    return lookup(window.getStage().getScene().getRoot(), id, type);
  }

  protected static <T extends Node> T lookup(
      final Node root, final String id, final Class<T> type) {
    return findById(root, id)
        .map(type::cast)
        .orElseThrow(() -> new AssertionError("No node with id " + id));
  }

  protected static <T extends Node> T lookupGeneric(
      final JavaFxWindow<?> window, final String id, final Class<? super T> type) {
    return castGeneric(lookup(window, id, Node.class), type);
  }

  protected static void typeText(final Node root, final String id, final String text) {
    lookup(root, id, TextInputControl.class).setText(text);
  }

  protected static <T extends Node> Optional<T> find(
      final JavaFxWindow<?> window, final String id, final Class<T> type) {
    return findById(window.getStage().getScene().getRoot(), id).map(type::cast);
  }

  @SuppressWarnings("unchecked")
  private static <T extends Node> T castGeneric(final Node node, final Class<? super T> type) {
    return (T) type.cast(node);
  }

  private static Optional<Node> findById(final Node node, final String id) {
    if (id.equals(node.getId())) {
      return Optional.of(node);
    }
    return getInnerNodes(node)
        .map(innerNode -> findById(innerNode, id))
        .flatMap(Optional::stream)
        .findFirst();
  }

  private static Stream<Node> getInnerNodes(final Node node) {
    return switch (node) {
      case TitledPane titledPane -> Stream.ofNullable(titledPane.getContent());
      case ScrollPane scrollPane -> Stream.ofNullable(scrollPane.getContent());
      case ToolBar toolBar -> toolBar.getItems().stream();
      case Parent parent -> parent.getChildrenUnmodifiable().stream();
      default -> Stream.empty();
    };
  }

  protected <T extends JavaFxWindow<?>> T waitForWindow(
      final JavaFxWindowsRegistry windowsRegistry, final Class<T> type)
      throws InterruptedException, ExecutionException, TimeoutException {
    return waitForJavaFx(
        () ->
            windowsRegistry.getVisibleWindows().stream()
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst());
  }

  protected String closeAlert(final JavaFxWindow<?> owner)
      throws InterruptedException, ExecutionException, TimeoutException {
    return answerDialog(owner, _ -> {});
  }

  protected String answerDialog(final JavaFxWindow<?> owner, final Consumer<DialogPane> answer)
      throws InterruptedException, ExecutionException, TimeoutException {
    return answerDialog(owner.getStage(), answer);
  }

  protected String answerDialog(final Window owner, final Consumer<DialogPane> answer)
      throws InterruptedException, ExecutionException, TimeoutException {
    return answerDialog(owner, answer, dialogPane -> dialogPane.lookupButton(ButtonType.OK));
  }

  protected String answerDialog(
      final JavaFxWindow<?> owner,
      final Consumer<DialogPane> answer,
      final Function<DialogPane, Node> button)
      throws InterruptedException, ExecutionException, TimeoutException {
    return answerDialog(owner.getStage(), answer, button);
  }

  private String answerDialog(
      final Window owner,
      final Consumer<DialogPane> answer,
      final Function<DialogPane, Node> button)
      throws InterruptedException, ExecutionException, TimeoutException {
    return waitForJavaFx(
        () ->
            Window.getWindows().stream()
                .filter(Stage.class::isInstance)
                .map(Stage.class::cast)
                .filter(stage -> Objects.equals(stage.getOwner(), owner))
                .map(Window::getScene)
                .filter(Objects::nonNull)
                .map(Scene::getRoot)
                .filter(DialogPane.class::isInstance)
                .map(DialogPane.class::cast)
                .findFirst()
                .map(
                    dialogPane -> {
                      final String content = Objects.toString(dialogPane.getContentText(), "");
                      answer.accept(dialogPane);
                      ((Button) button.apply(dialogPane)).fire();
                      return content;
                    }));
  }
}
