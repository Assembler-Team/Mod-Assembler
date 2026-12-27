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

package com.macuguita.modassembler.internal;

import com.macuguita.modassembler.Dependency;
import com.macuguita.modassembler.DependencyKind;
import com.macuguita.modassembler.Entrypoint;
import com.macuguita.modassembler.FabricSpec;
import com.macuguita.modassembler.MixinConfig;
import com.macuguita.modassembler.Person;
import com.macuguita.modassembler.Side;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Renders {@code fabric.mod.json}, schema version 1. */
public final class FabricModJson {
    private FabricModJson() {
    }

    public static String render(FabricSpec spec) {
        Problems problems = new Problems("fabric.mod.json");
        problems.checkCommon(spec, "[a-z][a-z0-9_-]{1,63}",
                "use 2 to 64 lowercase letters, digits, - or _, starting with a letter");
        String environment = spec.getEnvironment().get();
        if (!List.of("*", "client", "server").contains(environment)) {
            problems.add("environment '" + environment + "' is invalid: use \"client\", \"server\" or \"*\"");
        }
        problems.throwIfAny();

        Map<String, Object> json = new LinkedHashMap<>();
        json.put("schemaVersion", 1);
        json.put("id", spec.getModId().get());
        json.put("version", spec.getVersion().get());
        put(json, "name", spec.getName().getOrNull());
        put(json, "description", spec.getDescription().getOrNull());
        put(json, "authors", people(spec.getAuthors().get()));
        put(json, "contributors", people(spec.getContributors().get()));

        Map<String, Object> contact = new LinkedHashMap<>();
        put(contact, "homepage", spec.getHomepage().getOrNull());
        put(contact, "sources", spec.getSources().getOrNull());
        put(contact, "issues", spec.getIssues().getOrNull());
        contact.putAll(spec.getContact().get());
        put(json, "contact", contact);

        put(json, "license", single(spec.getLicenses().get()));
        put(json, "icon", spec.getIcon().getOrNull());
        json.put("environment", environment);
        put(json, "provides", spec.getProvides().get());

        Map<String, List<Object>> entrypoints = new LinkedHashMap<>();
        for (Entrypoint entrypoint : spec.getEntrypoints().get()) {
            entrypoints.computeIfAbsent(entrypoint.type(), type -> new ArrayList<>())
                    .add(entrypoint.adapter().isEmpty() ? entrypoint.value()
                            : ordered("adapter", entrypoint.adapter(), "value", entrypoint.value()));
        }
        put(json, "entrypoints", entrypoints);
        put(json, "languageAdapters", spec.getLanguageAdapters().get());
        put(json, "jars", spec.getJars().get().stream().map(jar -> Map.of("file", jar)).toList());
        put(json, "mixins", Problems.distinct(spec.getMixins().get()).stream().map(FabricModJson::mixin).toList());
        put(json, "accessWidener", spec.getAccessWidener().getOrNull());

        List<Dependency> dependencies = Problems.resolve(spec.getDependencies().get());
        for (DependencyKind kind : DependencyKind.values()) {
            Map<String, List<String>> versions = new LinkedHashMap<>();
            if (kind == DependencyKind.DEPENDS && spec.getJavaVersion().isPresent()
                    && dependencies.stream().noneMatch(d -> d.modId().equals("java"))) {
                versions.put("java", List.of(">=" + spec.getJavaVersion().get()));
            }
            for (Dependency dependency : dependencies) {
                if (dependency.kind() == kind) {
                    versions.computeIfAbsent(dependency.modId(), id -> new ArrayList<>())
                            .addAll(dependency.versions().toFabric());
                }
            }
            Map<String, Object> entries = new LinkedHashMap<>();
            versions.forEach((id, predicates) -> entries.put(id, single(predicates)));
            put(json, kind.name().toLowerCase(Locale.ROOT), entries);
        }
        put(json, "custom", spec.getCustom().get());
        return JsonWriter.write(json);
    }

    private static List<Object> people(List<Person> people) {
        return people.stream().map(person -> person.contact().isEmpty() ? (Object) person.name()
                : ordered("name", person.name(), "contact", person.contact())).toList();
    }

    private static Object mixin(MixinConfig mixin) {
        return mixin.side() == Side.BOTH ? mixin.config()
                : ordered("config", mixin.config(), "environment", environment(mixin.side()));
    }

    private static String environment(Side side) {
        return side == Side.BOTH ? "*" : side.name().toLowerCase(Locale.ROOT);
    }

    private static Object single(List<String> values) {
        return values.size() == 1 ? values.get(0) : values;
    }

    private static Map<String, Object> ordered(String key1, Object value1, String key2, Object value2) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(key1, value1);
        map.put(key2, value2);
        return map;
    }

    private static void put(Map<String, Object> json, String key, Object value) {
        boolean empty = value == null
                || value instanceof Collection<?> list && list.isEmpty()
                || value instanceof Map<?, ?> map && map.isEmpty();
        if (!empty) {
            json.put(key, value);
        }
    }
}
