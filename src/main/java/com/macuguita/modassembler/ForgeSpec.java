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

import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;

/** Contents of {@code META-INF/mods.toml}. */
public abstract class ForgeSpec extends ModsTomlSpec {
    /** Whether dedicated servers skip the mod. Needs a recent Forge version. */
    @Input
    @Optional
    public abstract Property<Boolean> getClientSideOnly();

    /** How client and server versions are compared, for example {@code NONE} or {@code MATCH_VERSION}. */
    @Input
    @Optional
    public abstract Property<String> getDisplayTest();

    @Override
    void inheritFrom(ModSpec shared) {
        super.inheritFrom(shared);
        getFilePath().convention("META-INF/mods.toml");
    }
}
