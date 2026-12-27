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
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An author or contributor. Only Fabric stores the contact details.
 *
 * <p>Not a record: the configuration cache of older Gradle 8 versions cannot restore those.
 */
public final class Person implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    private final Map<String, String> contact;

    public Person(String name, Map<String, String> contact) {
        this.name = name;
        this.contact = new LinkedHashMap<>(contact);
    }

    public String name() {
        return name;
    }

    public Map<String, String> contact() {
        return contact;
    }
}
