package org.wpcleaner.api.analysis;

/*
 * SPDX-FileCopyrightText: © 2026 Nicolas Vervelle <[WPCleaner](https://github.com/WPCleaner)>
 * SPDX-License-Identifier: Apache-2.0
 */

import org.springframework.stereotype.Service;
import org.wpcleaner.api.repository.extensiontag.ExtensionTagRepository;
import org.wpcleaner.api.repository.interwiki.InterwikiRepository;
import org.wpcleaner.api.repository.linktrail.LinkTrailRepository;
import org.wpcleaner.api.repository.magiclink.MagicLinkRepository;
import org.wpcleaner.api.repository.magicword.MagicWordRepository;
import org.wpcleaner.api.repository.mainpage.MainPageRepository;
import org.wpcleaner.api.repository.namespace.NamespaceRepository;
import org.wpcleaner.api.repository.protocol.ProtocolRepository;

@Service
public record PageAnalysisRepositories(
    ExtensionTagRepository extensionTagRepository,
    InterwikiRepository interwikiRepository,
    LinkTrailRepository linkTrailRepository,
    MagicLinkRepository magicLinkRepository,
    MagicWordRepository magicWordRepository,
    MainPageRepository mainPageRepository,
    NamespaceRepository namespaceRepository,
    ProtocolRepository protocolRepository) {}
