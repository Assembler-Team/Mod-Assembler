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

import java.util.List;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;

/** What {@code neoforge.mods.toml} and {@code mods.toml} have in common. */
public abstract class ModsTomlSpec extends ModSpec {
    /** The language loader. Defaults to {@code javafml}. */
    @Input
    public abstract Property<String> getModLoader();

    /** Accepted versions of the language loader. Required on Forge, where it is the major Forge version. */
    @Input
    @Optional
    public abstract Property<String> getLoaderVersion();

    /** Where the file goes inside the jar. */
    @Input
    public abstract Property<String> getFilePath();

    /** Path of the logo inside the jar. Defaults to the icon. */
    @Input
    @Optional
    public abstract Property<String> getLogoFile();

    /** Whether the logo is smoothed when scaled. */
    @Input
    @Optional
    public abstract Property<Boolean> getLogoBlur();

    /** URL of the update checker JSON. */
    @Input
    @Optional
    public abstract Property<String> getUpdateJsonUrl();

    /** Whether the mod's resources show up as their own resource pack. */
    @Input
    @Optional
    public abstract Property<Boolean> getShowAsResourcePack();

    /** Whether the mod's data shows up as its own data pack. */
    @Input
    @Optional
    public abstract Property<Boolean> getShowAsDataPack();

    /** Loader features the mod needs, as version ranges by feature name. */
    @Input
    public abstract MapProperty<String, String> getFeatures();

    /** The {@code modproperties} table, which other mods can read. */
    @Input
    public abstract MapProperty<String, Object> getModProperties();

    /** Extra keys for the top of the file, for anything without a property of its own. */
    @Input
    public abstract MapProperty<String, Object> getExtraRootKeys();

    /** Extra keys for the {@code [[mods]]} entry, for anything without a property of its own. */
    @Input
    public abstract MapProperty<String, Object> getExtraModKeys();

    /** Requires a loader feature, for example {@code feature("openGLVersion", "[4.6,)")}. */
    public void feature(String name, String versions) {
        getFeatures().put(name, VersionRange.parse(versions).toMaven());
    }

    /** Adds a {@code modproperties} value. */
    public void modProperty(String key, Object value) {
        getModProperties().put(key, value);
    }

    /** Adds a mixin config that only applies when all the given mods are present. NeoForge only. */
    public void mixin(String config, List<String> requiredMods) {
        getMixins().add(new MixinConfig(config, Side.BOTH, requiredMods));
    }

    @Override
    void inheritFrom(ModSpec shared) {
        super.inheritFrom(shared);
        getModLoader().convention("javafml");
        getLogoFile().convention(getIcon());
    }
}
