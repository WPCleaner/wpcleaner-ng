package org.wpcleaner.lib.check.algorithm.a5xx.a55x.a551;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.wpcleaner.api.analysis.Element;

record Line(int begin, int end, String content) implements Element {}
