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

import java.util.Map;

/** Writes the subset of TOML that mod metadata needs. */
final class TomlWriter {
    private final StringBuilder out = new StringBuilder();

    TomlWriter table(String... path) {
        return header("[", path, "]");
    }

    TomlWriter arrayTable(String... path) {
        return header("[[", path, "]]");
    }

    /** Writes a key, unless the value is null. */
    TomlWriter put(String key, Object value) {
        if (value != null) {
            key(key);
            out.append(" = ");
            value(value);
            out.append('\n');
        }
        return this;
    }

    TomlWriter putAll(Map<String, ?> values) {
        values.forEach(this::put);
        return this;
    }

    private TomlWriter header(String open, String[] path, String close) {
        out.append('\n').append(open);
        for (int i = 0; i < path.length; i++) {
            if (i > 0) {
                out.append('.');
            }
            key(path[i]);
        }
        out.append(close).append('\n');
        return this;
    }

    private void key(String key) {
        if (key.matches("[A-Za-z0-9_-]+")) {
            out.append(key);
        } else {
            Strings.quote(out, key);
        }
    }

    private void value(Object value) {
        if (value instanceof Map<?, ?> map) {
            String separator = "{ ";
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                out.append(separator);
                key(String.valueOf(entry.getKey()));
                out.append(" = ");
                value(entry.getValue());
                separator = ", ";
            }
            out.append(map.isEmpty() ? "{}" : " }");
        } else if (value instanceof Iterable<?> list) {
            String separator = "";
            out.append('[');
            for (Object item : list) {
                out.append(separator);
                value(item);
                separator = ", ";
            }
            out.append(']');
        } else {
            Strings.scalar(out, value);
        }
    }

    @Override
    public String toString() {
        return out.toString();
    }
}
