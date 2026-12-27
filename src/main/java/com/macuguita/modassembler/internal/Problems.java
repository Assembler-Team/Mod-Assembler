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
import com.macuguita.modassembler.MixinConfig;
import com.macuguita.modassembler.ModSpec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.gradle.api.InvalidUserDataException;

/** Collects everything wrong with a spec so it can be reported in one go. */
public final class Problems {
    private final String file;
    private final List<String> problems = new ArrayList<>();

    Problems(String file) {
        this.file = file;
    }

    void add(String problem) {
        problems.add(problem);
    }

    void checkCommon(ModSpec spec, String idPattern, String idRule) {
        String id = spec.getModId().getOrNull();
        if (id == null) {
            add("modId is not set");
        } else if (!id.matches(idPattern)) {
            add("modId '" + id + "' is invalid: " + idRule);
        }
        String version = spec.getVersion().getOrNull();
        if (version == null || version.isBlank() || version.equals("unspecified")) {
            add("version is not set. Set the project version, or version in the modAssembler block");
        }
    }

    void throwIfAny() {
        if (!problems.isEmpty()) {
            throw new InvalidUserDataException("Cannot generate " + file + ":\n  - "
                    + String.join("\n  - ", problems));
        }
    }

    /** Keeps the last declaration of every mixin config, so explicit ones win over detected ones. */
    public static List<MixinConfig> distinct(List<MixinConfig> mixins) {
        Map<String, MixinConfig> byConfig = new LinkedHashMap<>();
        mixins.forEach(mixin -> byConfig.put(mixin.config(), mixin));
        return new ArrayList<>(byConfig.values());
    }

    /** Drops shared dependencies on mods that the loader block declares itself. */
    static List<Dependency> resolve(List<Dependency> dependencies) {
        Set<String> overridden = dependencies.stream()
                .filter(d -> !d.inherited()).map(Dependency::modId).collect(Collectors.toSet());
        return dependencies.stream().filter(d -> !d.inherited() || !overridden.contains(d.modId())).toList();
    }
}
