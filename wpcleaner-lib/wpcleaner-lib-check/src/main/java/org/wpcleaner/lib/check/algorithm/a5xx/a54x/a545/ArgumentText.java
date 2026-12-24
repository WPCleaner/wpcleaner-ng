package org.wpcleaner.lib.check.algorithm.a5xx.a54x.a545;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */
import java.util.List;
import java.util.Optional;
import org.wpcleaner.api.analysis.comment.CommentBuilder;
import org.wpcleaner.api.analysis.comment.CommentElement;
import org.wpcleaner.api.analysis.template.TemplateParameter;

record ArgumentText(String text, List<CommentElement> comments, TemplateParameter parameter) {

  private static final char PIPE = '|';
  private static final char EQUAL = '=';
  private static final char NEW_LINE = '\n';
  private static final String SPACES = " \u00A0";

  ArgumentText {
    comments = List.copyOf(comments);
  }

  int begin() {
    return parameter.begin() - 1;
  }

  int end() {
    return parameter.end();
  }

  Optional<String> rewrite(final ParameterTarget target) {
    final String value = parameter.value();
    final String leading = value.substring(0, value.length() - value.stripLeading().length());
    final String trailing = value.substring(leading.length()).substring(value.strip().length());
    final String name = parameter.name();
    if (name == null) {
      return Optional.of(PIPE + leading + target.name() + EQUAL + target.value() + trailing);
    }
    final String writtenName = text.substring(parameter.begin(), end() - value.length() - 1);
    if (!writtenName.strip().equals(name)) {
      return Optional.empty();
    }
    return Optional.of(
        PIPE
            + writtenName.replace(name, target.name())
            + EQUAL
            + leading
            + target.value()
            + trailing);
  }

  String delete() {
    final String content = text.substring(begin(), end());
    final int lastNewLine = content.lastIndexOf(NEW_LINE);
    final boolean endsLine =
        lastNewLine >= 0 && content.substring(lastNewLine).isBlank() && !isAtLineStart();
    return endsLine ? content.substring(lastNewLine) : "";
  }

  String comment() {
    final int commentEnd = endOfContent();
    return CommentBuilder.from(text.substring(begin(), commentEnd)).build()
        + text.substring(commentEnd, end());
  }

  private boolean isAtLineStart() {
    int index = begin();
    while (index > 0 && SPACES.indexOf(text.charAt(index - 1)) >= 0) {
      index--;
    }
    return index > 0 && text.charAt(index - 1) == NEW_LINE;
  }

  private int endOfContent() {
    int index = end();
    while (index > parameter.begin()) {
      if (Character.isWhitespace(text.charAt(index - 1))) {
        index--;
      } else {
        final int contentEnd = index;
        final Optional<CommentElement> trailingComment =
            comments.stream().filter(comment -> comment.end() == contentEnd).findFirst();
        if (trailingComment.isEmpty()) {
          break;
        }
        index = trailingComment.get().begin();
      }
    }
    return index;
  }
}
