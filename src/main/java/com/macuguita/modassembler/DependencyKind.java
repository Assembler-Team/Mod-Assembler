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

/** How a dependency relates to the mod. Named after the {@code fabric.mod.json} keys. */
public enum DependencyKind {
    /** The game does not start without it. */
    DEPENDS,
    /** Fabric warns when it is missing. Optional on NeoForge and Forge. */
    RECOMMENDS,
    /** Purely informational on Fabric. Optional on NeoForge and Forge. */
    SUGGESTS,
    /** Warns when it is present. Forge cannot express this. */
    CONFLICTS,
    /** The game does not start with it. Forge cannot express this. */
    BREAKS
}
