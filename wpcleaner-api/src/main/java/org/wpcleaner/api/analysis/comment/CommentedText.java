package org.wpcleaner.api.analysis.comment;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.List;
import org.wpcleaner.api.analysis.Element;

public record CommentedText(String text, List<CommentElement> comments) {

  public CommentedText {
    comments = isSorted(comments) ? List.copyOf(comments) : sorted(comments);
  }

  public String withoutComments(final int begin, final int end) {
    final List<CommentElement> removedComments = commentsBetween(begin, end);
    if (removedComments.isEmpty()) {
      return text.substring(begin, end);
    }
    final StringBuilder result = new StringBuilder();
    int index = begin;
    for (final CommentElement comment : removedComments) {
      result.append(text, index, comment.begin());
      index = comment.end();
    }
    result.append(text, index, end);
    return result.toString();
  }

  public int indexOutsideComments(final char searched, final int begin, final int end) {
    int index = begin;
    for (final CommentElement comment : commentsBetween(begin, end)) {
      final int found = text.substring(index, comment.begin()).indexOf(searched);
      if (found >= 0) {
        return index + found;
      }
      index = comment.end();
    }
    final int found = text.substring(index, end).indexOf(searched);
    return found >= 0 ? index + found : -1;
  }

  public int skipWhitespaceAndComments(final int begin, final int end) {
    int index = begin;
    boolean skipped = true;
    while (skipped) {
      skipped = false;
      while (index < end && Character.isWhitespace(text.charAt(index))) {
        index++;
      }
      if (!text.startsWith(CommentElement.TOKEN_START, index)) {
        return index;
      }
      for (int position = firstCommentFrom(index);
          position < comments.size() && comments.get(position).begin() == index;
          position++) {
        final CommentElement comment = comments.get(position);
        if (comment.end() <= end) {
          index = comment.end();
          skipped = true;
        }
      }
    }
    return index;
  }

  private List<CommentElement> commentsBetween(final int begin, final int end) {
    final List<CommentElement> result = new ArrayList<>();
    for (int position = firstCommentFrom(begin);
        position < comments.size() && comments.get(position).begin() < end;
        position++) {
      final CommentElement comment = comments.get(position);
      if (comment.end() <= end) {
        result.add(comment);
      }
    }
    return result;
  }

  private int firstCommentFrom(final int index) {
    int low = 0;
    int high = comments.size();
    while (low < high) {
      final int middle = (low + high) >>> 1;
      if (comments.get(middle).begin() < index) {
        low = middle + 1;
      } else {
        high = middle;
      }
    }
    return low;
  }

  private static boolean isSorted(final List<CommentElement> comments) {
    for (int position = 1; position < comments.size(); position++) {
      if (Element.COMPARATOR.compare(comments.get(position - 1), comments.get(position)) > 0) {
        return false;
      }
    }
    return true;
  }

  private static List<CommentElement> sorted(final List<CommentElement> comments) {
    return comments.stream().sorted(Element.COMPARATOR).toList();
  }
}
