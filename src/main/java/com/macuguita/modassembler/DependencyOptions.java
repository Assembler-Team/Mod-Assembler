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

/** Extra dependency settings. Fabric has no equivalent for any of them and ignores them. */
public class DependencyOptions {
    Side side = Side.BOTH;
    Dependency.Ordering ordering = Dependency.Ordering.NONE;
    String reason = "";

    /** The dependency only matters on the client. */
    public void clientOnly() {
        side = Side.CLIENT;
    }

    /** The dependency only matters on the dedicated server. */
    public void serverOnly() {
        side = Side.SERVER;
    }

    /** This mod loads before the dependency. */
    public void loadBefore() {
        ordering = Dependency.Ordering.BEFORE;
    }

    /** This mod loads after the dependency. */
    public void loadAfter() {
        ordering = Dependency.Ordering.AFTER;
    }

    /** Message shown to the user when the dependency is not satisfied. NeoForge only. */
    public void reason(String message) {
        reason = message;
    }
}
