package org.wpcleaner.api.api.query.prop.templates;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.wpcleaner.api.api.Limit;
import org.wpcleaner.api.api.query.prop.templates.TemplatesParameters.Direction;
import org.wpcleaner.api.repository.namespace.Namespace;

public record TemplatesQuery(
    @Nullable Direction direction,
    @Nullable Limit limit,
    @Nullable Set<Namespace> namespace,
    @Nullable List<String> templates) {

  public Builder builder() {
    return emptyBuilder()
        .direction(direction)
        .limit(limit)
        .namespace(namespace)
        .templates(templates);
  }

  public static Builder emptyBuilder() {
    return new Builder();
  }

  public static class Builder {

    @Nullable private Direction direction;
    @Nullable private Limit limit;
    @Nullable private Set<Namespace> namespace;
    @Nullable private List<String> templates;

    public Builder direction(@Nullable final Direction direction) {
      this.direction = direction;
      return this;
    }

    public Builder limit(@Nullable final Limit limit) {
      this.limit = limit;
      return this;
    }

    public Builder namespace(@Nullable final Set<Namespace> namespace) {
      this.namespace = namespace;
      return this;
    }

    public Builder templates(@Nullable final List<String> templates) {
      this.templates = templates;
      return this;
    }

    public TemplatesQuery build() {
      return new TemplatesQuery(direction, limit, namespace, templates);
    }
  }
}
