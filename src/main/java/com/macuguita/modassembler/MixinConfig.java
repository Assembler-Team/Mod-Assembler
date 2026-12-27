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
import java.util.ArrayList;
import java.util.List;

/**
 * A mixin config file. {@code side} is used by Fabric, {@code requiredMods} by NeoForge.
 *
 * <p>Not a record: the configuration cache of older Gradle 8 versions cannot restore those.
 */
public final class MixinConfig implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String config;
    private final Side side;
    private final List<String> requiredMods;

    public MixinConfig(String config, Side side, List<String> requiredMods) {
        this.config = config;
        this.side = side;
        this.requiredMods = new ArrayList<>(requiredMods);
    }

    public String config() {
        return config;
    }

    public Side side() {
        return side;
    }

    public List<String> requiredMods() {
        return requiredMods;
    }
}
