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

import java.util.Iterator;
import java.util.Map;

/** Writes maps, collections and scalars as indented JSON. */
final class JsonWriter {
    private JsonWriter() {
    }

    static String write(Map<String, ?> root) {
        StringBuilder out = new StringBuilder();
        value(out, root, "");
        return out.append('\n').toString();
    }

    private static void value(StringBuilder out, Object value, String indent) {
        if (value instanceof Map<?, ?> map) {
            Iterator<? extends Map.Entry<?, ?>> entries = map.entrySet().iterator();
            out.append('{');
            while (entries.hasNext()) {
                Map.Entry<?, ?> entry = entries.next();
                out.append('\n').append(indent).append("  ");
                Strings.quote(out, String.valueOf(entry.getKey()));
                out.append(": ");
                value(out, entry.getValue(), indent + "  ");
                out.append(entries.hasNext() ? "," : "\n" + indent);
            }
            out.append('}');
        } else if (value instanceof Iterable<?> list) {
            Iterator<?> items = list.iterator();
            out.append('[');
            while (items.hasNext()) {
                out.append('\n').append(indent).append("  ");
                value(out, items.next(), indent + "  ");
                out.append(items.hasNext() ? "," : "\n" + indent);
            }
            out.append(']');
        } else {
            Strings.scalar(out, value);
        }
    }
}
