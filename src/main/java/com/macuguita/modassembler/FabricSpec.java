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
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;

/** Contents of {@code fabric.mod.json}. */
public abstract class FabricSpec extends ModSpec {
    /** Where the mod runs: {@code client}, {@code server}, or {@code *} for both, which is the default. */
    @Input
    public abstract Property<String> getEnvironment();

    /** Entrypoints of every type. */
    @Input
    public abstract ListProperty<Entrypoint> getEntrypoints();

    /** Path of the access widener or class tweaker inside the jar. */
    @Input
    @Optional
    public abstract Property<String> getAccessWidener();

    /** Other mod ids this mod stands in for. */
    @Input
    public abstract ListProperty<String> getProvides();

    /** Nested jars. Loom fills these in by itself for {@code include} dependencies. */
    @Input
    public abstract ListProperty<String> getJars();

    /** Language adapters, by name. */
    @Input
    public abstract MapProperty<String, String> getLanguageAdapters();

    /** Contact entries besides homepage, sources and issues, such as {@code discord} or {@code email}. */
    @Input
    public abstract MapProperty<String, String> getContact();

    /** The {@code custom} object. Values can be strings, numbers, booleans, lists and maps. */
    @Input
    public abstract MapProperty<String, Object> getCustom();

    /** The mod is not loaded on dedicated servers. */
    public void clientOnly() {
        getEnvironment().set("client");
    }

    /** The mod is not loaded on clients. */
    public void serverOnly() {
        getEnvironment().set("server");
    }

    /** Adds an entrypoint, for example {@code entrypoint("main", "com.example.ExampleMod")}. */
    public void entrypoint(String type, String value) {
        entrypoint(type, value, "");
    }

    /** Adds an entrypoint that uses a language adapter such as {@code kotlin}. */
    public void entrypoint(String type, String value, String adapter) {
        getEntrypoints().add(new Entrypoint(type, value, adapter));
    }

    /** Adds a contact entry. */
    public void contact(String type, String value) {
        getContact().put(type, value);
    }

    /** Adds a value to the {@code custom} object. */
    public void custom(String key, Object value) {
        getCustom().put(key, value);
    }
}
