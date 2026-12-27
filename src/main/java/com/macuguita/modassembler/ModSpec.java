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
import java.util.Map;
import org.gradle.api.Action;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;

/**
 * Metadata every loader understands.
 *
 * <p>Set it once in the {@code modAssembler} block. Loader blocks start with the shared values: assigning a property
 * there replaces the shared value for that loader, and methods such as {@link #mixin} and {@link #depends} add to it.
 */
public abstract class ModSpec {
    /** The mod id. */
    @Input
    @Optional
    public abstract Property<String> getModId();

    /** The mod version. Defaults to the project version. */
    @Input
    @Optional
    public abstract Property<String> getVersion();

    /** The display name. */
    @Input
    @Optional
    public abstract Property<String> getName();

    /** The description. Defaults to the project description. */
    @Input
    @Optional
    public abstract Property<String> getDescription();

    /** SPDX license identifiers. NeoForge and Forge require at least one. */
    @Input
    public abstract ListProperty<String> getLicenses();

    /** The authors. */
    @Input
    public abstract ListProperty<Person> getAuthors();

    /** Other contributors, written as credits on NeoForge and Forge. */
    @Input
    public abstract ListProperty<Person> getContributors();

    /** Homepage URL. */
    @Input
    @Optional
    public abstract Property<String> getHomepage();

    /** Source code URL. Only Fabric has a field for it. */
    @Input
    @Optional
    public abstract Property<String> getSources();

    /** Issue tracker URL. */
    @Input
    @Optional
    public abstract Property<String> getIssues();

    /** Path of a square PNG inside the jar. */
    @Input
    @Optional
    public abstract Property<String> getIcon();

    /** The oldest Java version the mod runs on. */
    @Input
    @Optional
    public abstract Property<Integer> getJavaVersion();

    /** Mixin configs. */
    @Input
    public abstract ListProperty<MixinConfig> getMixins();

    /** Dependencies of every {@link DependencyKind}. */
    @Input
    public abstract ListProperty<Dependency> getDependencies();

    /** Adds a license, as an SPDX identifier. */
    public void license(String spdxId) {
        getLicenses().add(spdxId);
    }

    /** Adds an author. */
    public void author(String name) {
        author(name, Map.of());
    }

    /** Adds an author with contact details, such as {@code homepage} or {@code email}. */
    public void author(String name, Map<String, String> contact) {
        getAuthors().add(new Person(name, contact));
    }

    /** Adds a contributor. */
    public void contributor(String name) {
        contributor(name, Map.of());
    }

    /** Adds a contributor with contact details, such as {@code homepage} or {@code email}. */
    public void contributor(String name, Map<String, String> contact) {
        getContributors().add(new Person(name, contact));
    }

    /** Adds a mixin config. */
    public void mixin(String config) {
        getMixins().add(new MixinConfig(config, Side.BOTH, List.of()));
    }

    /** Adds a mixin config that Fabric only applies on the client. */
    public void clientMixin(String config) {
        getMixins().add(new MixinConfig(config, Side.CLIENT, List.of()));
    }

    /** Adds a mixin config that Fabric only applies on the dedicated server. */
    public void serverMixin(String config) {
        getMixins().add(new MixinConfig(config, Side.SERVER, List.of()));
    }

    /** Requires a mod, in any version. */
    public void depends(String modId) {
        depends(modId, "*");
    }

    /** Requires a mod, in any version, with extra settings. */
    public void depends(String modId, Action<? super DependencyOptions> action) {
        depends(modId, "*", action);
    }

    /** Requires a mod. See {@link VersionRange} for the accepted syntax. */
    public void depends(String modId, String versions) {
        depends(modId, versions, options -> { });
    }

    /** Requires a mod, with extra settings. See {@link VersionRange} for the accepted syntax. */
    public void depends(String modId, String versions, Action<? super DependencyOptions> action) {
        Dependency dependency = dependency(DependencyKind.DEPENDS, modId, action);
        getDependencies().add(dependency.withVersions(versions));
    }

    /** Requires a mod, with a version from a provider such as a version catalog entry. */
    public void depends(String modId, Provider<String> versions) {
        depends(modId, versions, options -> { });
    }

    /** Requires a mod, with a version from a provider and extra settings. */
    public void depends(String modId, Provider<String> versions, Action<? super DependencyOptions> action) {
        Dependency dependency = dependency(DependencyKind.DEPENDS, modId, action);
        getDependencies().add(versions.map(dependency::withVersions));
    }

    /** Recommends a mod, in any version. */
    public void recommends(String modId) {
        recommends(modId, "*");
    }

    /** Recommends a mod, in any version, with extra settings. */
    public void recommends(String modId, Action<? super DependencyOptions> action) {
        recommends(modId, "*", action);
    }

    /** Recommends a mod. See {@link VersionRange} for the accepted syntax. */
    public void recommends(String modId, String versions) {
        recommends(modId, versions, options -> { });
    }

    /** Recommends a mod, with extra settings. See {@link VersionRange} for the accepted syntax. */
    public void recommends(String modId, String versions, Action<? super DependencyOptions> action) {
        Dependency dependency = dependency(DependencyKind.RECOMMENDS, modId, action);
        getDependencies().add(dependency.withVersions(versions));
    }

    /** Recommends a mod, with a version from a provider such as a version catalog entry. */
    public void recommends(String modId, Provider<String> versions) {
        recommends(modId, versions, options -> { });
    }

    /** Recommends a mod, with a version from a provider and extra settings. */
    public void recommends(String modId, Provider<String> versions, Action<? super DependencyOptions> action) {
        Dependency dependency = dependency(DependencyKind.RECOMMENDS, modId, action);
        getDependencies().add(versions.map(dependency::withVersions));
    }

    /** Suggests a mod, in any version. */
    public void suggests(String modId) {
        suggests(modId, "*");
    }

    /** Suggests a mod, in any version, with extra settings. */
    public void suggests(String modId, Action<? super DependencyOptions> action) {
        suggests(modId, "*", action);
    }

    /** Suggests a mod. See {@link VersionRange} for the accepted syntax. */
    public void suggests(String modId, String versions) {
        suggests(modId, versions, options -> { });
    }

    /** Suggests a mod, with extra settings. See {@link VersionRange} for the accepted syntax. */
    public void suggests(String modId, String versions, Action<? super DependencyOptions> action) {
        Dependency dependency = dependency(DependencyKind.SUGGESTS, modId, action);
        getDependencies().add(dependency.withVersions(versions));
    }

    /** Suggests a mod, with a version from a provider such as a version catalog entry. */
    public void suggests(String modId, Provider<String> versions) {
        suggests(modId, versions, options -> { });
    }

    /** Suggests a mod, with a version from a provider and extra settings. */
    public void suggests(String modId, Provider<String> versions, Action<? super DependencyOptions> action) {
        Dependency dependency = dependency(DependencyKind.SUGGESTS, modId, action);
        getDependencies().add(versions.map(dependency::withVersions));
    }

    /** Discourages a mod, in any version. */
    public void conflicts(String modId) {
        conflicts(modId, "*");
    }

    /** Discourages a mod, in any version, with extra settings. */
    public void conflicts(String modId, Action<? super DependencyOptions> action) {
        conflicts(modId, "*", action);
    }

    /** Discourages a mod. See {@link VersionRange} for the accepted syntax. */
    public void conflicts(String modId, String versions) {
        conflicts(modId, versions, options -> { });
    }

    /** Discourages a mod, with extra settings. See {@link VersionRange} for the accepted syntax. */
    public void conflicts(String modId, String versions, Action<? super DependencyOptions> action) {
        Dependency dependency = dependency(DependencyKind.CONFLICTS, modId, action);
        getDependencies().add(dependency.withVersions(versions));
    }

    /** Discourages a mod, with a version from a provider such as a version catalog entry. */
    public void conflicts(String modId, Provider<String> versions) {
        conflicts(modId, versions, options -> { });
    }

    /** Discourages a mod, with a version from a provider and extra settings. */
    public void conflicts(String modId, Provider<String> versions, Action<? super DependencyOptions> action) {
        Dependency dependency = dependency(DependencyKind.CONFLICTS, modId, action);
        getDependencies().add(versions.map(dependency::withVersions));
    }

    /** Refuses to load with a mod, in any version. */
    public void breaks(String modId) {
        breaks(modId, "*");
    }

    /** Refuses to load with a mod, in any version, with extra settings. */
    public void breaks(String modId, Action<? super DependencyOptions> action) {
        breaks(modId, "*", action);
    }

    /** Refuses to load with a mod. See {@link VersionRange} for the accepted syntax. */
    public void breaks(String modId, String versions) {
        breaks(modId, versions, options -> { });
    }

    /** Refuses to load with a mod, with extra settings. See {@link VersionRange} for the accepted syntax. */
    public void breaks(String modId, String versions, Action<? super DependencyOptions> action) {
        Dependency dependency = dependency(DependencyKind.BREAKS, modId, action);
        getDependencies().add(dependency.withVersions(versions));
    }

    /** Refuses to load with a mod, with a version from a provider such as a version catalog entry. */
    public void breaks(String modId, Provider<String> versions) {
        breaks(modId, versions, options -> { });
    }

    /** Refuses to load with a mod, with a version from a provider and extra settings. */
    public void breaks(String modId, Provider<String> versions, Action<? super DependencyOptions> action) {
        Dependency dependency = dependency(DependencyKind.BREAKS, modId, action);
        getDependencies().add(versions.map(dependency::withVersions));
    }

    private static Dependency dependency(DependencyKind kind, String modId, Action<? super DependencyOptions> action) {
        DependencyOptions options = new DependencyOptions();
        action.execute(options);
        return new Dependency(
                modId, kind, VersionRange.ANY, options.side, options.ordering, options.reason, false);
    }

    void inheritFrom(ModSpec shared) {
        getModId().convention(shared.getModId());
        getVersion().convention(shared.getVersion());
        getName().convention(shared.getName());
        getDescription().convention(shared.getDescription());
        getHomepage().convention(shared.getHomepage());
        getSources().convention(shared.getSources());
        getIssues().convention(shared.getIssues());
        getIcon().convention(shared.getIcon());
        getJavaVersion().convention(shared.getJavaVersion());
        // Live providers, so values added to the shared block later on are still picked up.
        getLicenses().addAll(shared.getLicenses());
        getAuthors().addAll(shared.getAuthors());
        getContributors().addAll(shared.getContributors());
        getMixins().addAll(shared.getMixins());
        getDependencies().addAll(shared.getDependencies()
                .map(list -> list.stream().map(Dependency::asInherited).toList()));
    }
}
