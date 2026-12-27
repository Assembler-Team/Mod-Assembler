/*
 * Copyright 2026 macuguita and To0pa
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by
 * the European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy of the Licence at:
 *
 * https://joinup.ec.europa.eu/software/page/eupl
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Licence for the specific language governing permissions and
 * limitations under the Licence.
 */

package com.macuguita.modassembler;

import java.io.Serializable;

/**
 * A dependency on another mod.
 *
 * <p>Not a record: the configuration cache of older Gradle 8 versions cannot restore those.
 */
public final class Dependency implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String modId;
    private final DependencyKind kind;
    private final VersionRange versions;
    private final Side side;
    private final Ordering ordering;
    private final String reason;
    private final boolean inherited;

    public Dependency(
            String modId, DependencyKind kind, VersionRange versions, Side side,
            Ordering ordering, String reason, boolean inherited) {
        this.modId = modId;
        this.kind = kind;
        this.versions = versions;
        this.side = side;
        this.ordering = ordering;
        this.reason = reason;
        this.inherited = inherited;
    }

    public String modId() {
        return modId;
    }

    public DependencyKind kind() {
        return kind;
    }

    public VersionRange versions() {
        return versions;
    }

    public Side side() {
        return side;
    }

    public Ordering ordering() {
        return ordering;
    }

    public String reason() {
        return reason;
    }

    /** Whether it comes from the shared block rather than a loader block. */
    public boolean inherited() {
        return inherited;
    }

    /** Load order relative to the dependency. Only used by NeoForge and Forge. */
    public enum Ordering {
        NONE,
        BEFORE,
        AFTER
    }

    Dependency withVersions(String range) {
        return new Dependency(modId, kind, VersionRange.parse(range), side, ordering, reason, inherited);
    }

    Dependency asInherited() {
        return new Dependency(modId, kind, versions, side, ordering, reason, true);
    }
}
