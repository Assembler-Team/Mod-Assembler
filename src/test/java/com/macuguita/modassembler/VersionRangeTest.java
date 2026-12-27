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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class VersionRangeTest {
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        // input ; maven ; fabric
        "[1.21,1.22)      ; [1.21,1.22)     ; >=1.21 <1.22",
        "(1.0,2.0]        ; (1.0,2.0]       ; >1.0 <=2.0",
        "[1.21.1]         ; [1.21.1]        ; =1.21.1",
        "[1.0,)           ; [1.0,)          ; >=1.0",
        "(,2.0)           ; (,2.0)          ; <2.0",
        "1.21.1           ; [1.21.1,)       ; >=1.21.1",
        "=1.21.1          ; [1.21.1]        ; =1.21.1",
        ">=1.21 <1.22     ; [1.21,1.22)     ; >=1.21 <1.22",
        ">= 1.21          ; [1.21,)         ; >=1.21",
        "~1.21.4          ; [1.21.4,1.22-alpha) ; ~1.21.4",
        "~1               ; [1,1.1-alpha)   ; ~1",
        "^1.2.3           ; [1.2.3,2-alpha) ; ^1.2.3",
        "1.21.x           ; [1.21-alpha,1.22-alpha) ; 1.21.x",
        "1.x              ; [1-alpha,2-alpha) ; 1.x",
        ">=26-            ; [26-alpha,)     ; >=26-",
        ">=26- <27-       ; [26-alpha,27-alpha) ; >=26- <27-",
        "[26-alpha,27)    ; [26-alpha,27)   ; >=26- <27",
        ">=1.9 >=1.10     ; [1.10,)         ; >=1.9 >=1.10",
        "<=2 <2           ; (,2)            ; <=2 <2",
        ">=1.0-beta <=1.0 ; [1.0-beta,1.0]  ; >=1.0-beta <=1.0",
        "0.150.0+26.4.1   ; [0.150.0+26.4.1,) ; >=0.150.0+26.4.1",
    })
    void convertsBothWays(String input, String maven, String fabric) {
        VersionRange range = VersionRange.parse(input);
        assertEquals(maven, range.toMaven());
        assertEquals(List.of(fabric), range.toFabric());
    }

    @Test
    void convertsAlternatives() {
        assertEquals(List.of("=1.20.1", ">=1.21"), VersionRange.parse("[1.20.1],[1.21,)").toFabric());
        assertEquals("[1.20.1],[1.21,)", VersionRange.parse("=1.20.1 || >=1.21").toMaven());
    }

    /** Every translation has to accept the same versions according to the loaders' own version code. */
    @ParameterizedTest
    @ValueSource(strings = {
        "26", ">=26-", "<26-", ">=26- <27-", "<27", "~26.1", "^26.1", "26.1.x", "26.x", "26.1.2.x", "=26.1", ">26.1 <=26.4",
        "=26.1 || >=26.3-", "[26-alpha,)", "[26,27)", "[26,27-alpha)", "(26.1,26.4]", "(,26-alpha)", "[26.1],[26.3,)", "[26.1-rc.1,)"})
    void bothLoadersAgree(String input) throws Exception {
        VersionRange range = VersionRange.parse(input);
        var maven = org.apache.maven.artifact.versioning.VersionRange.createFromVersionSpec(range.toMaven());
        var fabric = VersionPredicate.parse(range.toFabric());
        for (String base : List.of("25.4", "26", "26.0.1", "26.1", "26.1.2", "26.1.2.5", "26.1.3", "26.2", "26.3", "26.4", "27", "27.1", "28")) {
            for (String suffix : List.of("", "-alpha.1", "-beta.1", "-beta.2", "-rc.1", "-snapshot.3")) {
                String version = base + suffix;
                Version parsed = Version.parse(version);
                assertEquals(
                        fabric.stream().anyMatch(p -> p.test(parsed)),
                        maven.containsVersion(new DefaultArtifactVersion(version)),
                        version + " in " + range.toFabric() + " / " + range.toMaven());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"*", "", " ", "(,)"})
    void any(String input) {
        assertTrue(VersionRange.parse(input).isAny());
        assertEquals(List.of("*"), VersionRange.parse(input).toFabric());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "[1.0", "[1.0,2.0", "(1.0)", "[1,2,3]", "[2.0,1.0]", "[1.0,1.0)", "[1.0,2.0)[3.0,)", "[1.0,2.0),",
        ">=2 <1", "~abc", ">=1.x", ">=", "1.0 ||", "${version}"})
    void rejectsNonsense(String input) {
        String message = assertThrows(IllegalArgumentException.class, () -> VersionRange.parse(input)).getMessage();
        assertTrue(message.contains("'" + input + "'"), message);
    }
}
