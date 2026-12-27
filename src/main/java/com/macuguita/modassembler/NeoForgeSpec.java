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

import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;

/** Contents of {@code META-INF/neoforge.mods.toml}. */
public abstract class NeoForgeSpec extends ModsTomlSpec {
    /** Access transformer files inside the jar. */
    @Input
    public abstract ListProperty<String> getAccessTransformers();

    /** Square icon for the mod list of recent NeoForge versions. Defaults to the icon. */
    @Input
    @Optional
    public abstract Property<String> getIconFile();

    /** Banner for the mod list of recent NeoForge versions. */
    @Input
    @Optional
    public abstract Property<String> getBannerFile();

    /** Path of the enum extensions JSON inside the jar. */
    @Input
    @Optional
    public abstract Property<String> getEnumExtensions();

    /** Path of the feature flags JSON inside the jar. */
    @Input
    @Optional
    public abstract Property<String> getFeatureFlags();

    /** Adds an access transformer. */
    public void accessTransformer(String path) {
        getAccessTransformers().add(path);
    }

    @Override
    void inheritFrom(ModSpec shared) {
        super.inheritFrom(shared);
        getFilePath().convention("META-INF/neoforge.mods.toml");
        getIconFile().convention(getIcon());
    }
}
