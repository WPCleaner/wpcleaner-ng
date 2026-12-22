package org.wpcleaner.api.analysis.wiki;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.analysis.Element;
import org.wpcleaner.api.analysis.TextBrowser;
import org.wpcleaner.api.analysis.image.ImageElement;
import org.wpcleaner.api.analysis.image.ImageParameter;
import org.wpcleaner.api.analysis.pagetitle.PageTitle;
import org.wpcleaner.api.analysis.pagetitle.PageTitleNormalizer;
import org.wpcleaner.api.repository.namespace.CommonNamespaces;
import org.wpcleaner.api.repository.namespace.Namespace;

final class ImageAnalyzer {

  private static final char NAMESPACE_SEPARATOR = ':';
  private static final int TWO = 2;
  private static final char TABLE_BRACE_OPEN = '{';
  private static final char TABLE_BRACE_CLOSE = '}';
  private static final char NEW_LINE = '\n';

  private final String text;
  private final TextBrowser textBrowser;
  @Nullable private final Namespace fileNamespace;
  private final PageTitleNormalizer pageTitleNormalizer;
  private final ImageParameterFactory parameterFactory;
  private final Map<Integer, Integer> curlyBracketEnds;
  private final List<ImageElement> images;

  ImageAnalyzer(
      final String text,
      final TextBrowser textBrowser,
      final List<Namespace> namespaces,
      final PageTitleNormalizer pageTitleNormalizer,
      final ImageParameterFactory parameterFactory,
      final List<? extends Element> curlyBracketElements) {
    this.text = text;
    this.textBrowser = textBrowser;
    this.fileNamespace = Namespace.findNamespace(namespaces, CommonNamespaces.FILE.id).orElse(null);
    this.pageTitleNormalizer = pageTitleNormalizer;
    this.parameterFactory = parameterFactory;
    this.curlyBracketEnds = new HashMap<>();
    curlyBracketElements.forEach(
        element -> curlyBracketEnds.merge(element.begin(), element.end(), Math::max));
    this.images = new ArrayList<>();
  }

  List<ImageElement> getImages() {
    return images;
  }

  boolean analyze(final int begin, final String target, final int separatorIndex) {
    final int column = target.indexOf(NAMESPACE_SEPARATOR);
    if (column <= 0 || fileNamespace == null) {
      return false;
    }
    final String namespace = PageTitleNormalizer.normalizeSpaces(target.substring(0, column));
    if (!fileNamespace.isPossibleName(namespace)) {
      return false;
    }
    final String name = target.substring(column + 1).trim();
    final Optional<PageTitle> title =
        pageTitleNormalizer.normalize(target, CommonNamespaces.MAIN.id);
    if (title.isEmpty()) {
      return false;
    }
    final Optional<ImageElement> image =
        new ParameterScan(separatorIndex).scan(begin, namespace, name, title.get());
    image.ifPresent(images::add);
    return image.isPresent();
  }

  private final class ParameterScan {

    private final int separatorIndex;
    private final List<ImageParameter> parameters;
    private TextBrowser.Cursor cursor;
    private int parameterBegin;
    private int linkDepth;
    private int tableDepth;

    private ParameterScan(final int separatorIndex) {
      this.separatorIndex = separatorIndex;
      this.parameters = new ArrayList<>();
      this.cursor = textBrowser.cursor(separatorIndex);
      this.parameterBegin = separatorIndex + 1;
      this.linkDepth = 0;
      this.tableDepth = 0;
    }

    private Optional<ImageElement> scan(
        final int begin, final String namespace, final String name, final PageTitle title) {
      while (cursor.getIndex() < text.length()) {
        final int index = cursor.getIndex();
        final Integer curlyBracketEnd = curlyBracketEnds.get(index);
        if (curlyBracketEnd == null) {
          final OptionalInt end = analyzeCharacter(index);
          if (end.isPresent()) {
            return Optional.of(
                new ImageElement(begin, end.getAsInt(), namespace, name, title, parameters));
          }
        } else {
          cursor = textBrowser.cursor(curlyBracketEnd);
        }
      }
      return Optional.empty();
    }

    private OptionalInt analyzeCharacter(final int index) {
      final char currentChar = text.charAt(index);
      cursor.moveNext();
      final boolean doubled = isFollowedBy(currentChar);
      if (moveOverTableBoundary(index, currentChar)) {
        return OptionalInt.empty();
      }
      if (currentChar == SquareBracketAnalyzer.OPEN && doubled) {
        linkDepth++;
        cursor.moveNext();
      } else if (currentChar == SquareBracketAnalyzer.CLOSE && doubled) {
        if (linkDepth == 0) {
          final int parameterEnd = computeLastParameterEnd(index);
          addParameter(parameterEnd);
          return OptionalInt.of(parameterEnd + TWO);
        }
        linkDepth--;
        cursor.moveNext();
      } else if (isOptionSeparator(currentChar)) {
        addParameter(index);
        parameterBegin = index + 1;
      }
      return OptionalInt.empty();
    }

    private void addParameter(final int parameterEnd) {
      if (parameterEnd > separatorIndex) {
        parameters.add(parameterFactory.create(parameterBegin, parameterEnd));
      }
    }

    private int computeLastParameterEnd(final int closingIndex) {
      final boolean thirdClosingBracket =
          closingIndex + TWO < text.length()
              && text.charAt(closingIndex + TWO) == SquareBracketAnalyzer.CLOSE;
      final boolean openingBracket =
          text.substring(separatorIndex, closingIndex).indexOf(SquareBracketAnalyzer.OPEN) >= 0;
      return thirdClosingBracket && openingBracket ? closingIndex + 1 : closingIndex;
    }

    private boolean isFollowedBy(final char nextChar) {
      return cursor.samePart()
          && cursor.getIndex() < text.length()
          && text.charAt(cursor.getIndex()) == nextChar;
    }

    private boolean isOptionSeparator(final char currentChar) {
      return currentChar == SquareBracketAnalyzer.PIPE && linkDepth == 0 && tableDepth == 0;
    }

    private boolean moveOverTableBoundary(final int index, final char currentChar) {
      if (isTableStart(index, currentChar)) {
        tableDepth++;
      } else if (isTableEnd(index, currentChar)) {
        tableDepth--;
      } else {
        return false;
      }
      cursor.moveNext();
      return true;
    }

    private boolean isTableStart(final int index, final char currentChar) {
      return currentChar == TABLE_BRACE_OPEN
          && isFollowedBy(SquareBracketAnalyzer.PIPE)
          && isAtLineStart(index);
    }

    private boolean isTableEnd(final int index, final char currentChar) {
      return tableDepth > 0
          && currentChar == SquareBracketAnalyzer.PIPE
          && isFollowedBy(TABLE_BRACE_CLOSE)
          && isAtLineStart(index);
    }

    private boolean isAtLineStart(final int index) {
      int previous = index - 1;
      while (previous > separatorIndex && isLineSpace(text.charAt(previous))) {
        previous--;
      }
      return previous > separatorIndex && text.charAt(previous) == NEW_LINE;
    }

    private static boolean isLineSpace(final char character) {
      return character == ' ' || character == '\t';
    }
  }
}
