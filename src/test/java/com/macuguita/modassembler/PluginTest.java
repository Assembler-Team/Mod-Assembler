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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlParser;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PluginTest {
    private static final String PLUGINS = "plugins { id(\"" + System.getProperty("pluginId") + "\") }\n";

    private static final String FULL = PLUGINS + """
            version = "1.2.3"
            modAssembler {
                modId = "examplemod"
                name = "Example \\"Mod\\""
                description = "Line one\\nC:\\\\path é"
                license("MIT")
                author("Alice")
                author("Bob", mapOf("homepage" to "https://bob.example"))
                contributor("Carol")
                homepage = "https://example.com"
                sources = "https://example.com/src"
                issues = "https://example.com/issues"
                icon = "icon.png"
                javaVersion = 21
                mixin("examplemod.mixins.json")
                depends("minecraft", "[1.21,1.22)")
                suggests("jei") { clientOnly(); loadAfter() }
                breaks("badmod", "<2.0") { reason("It crashes") }

                fabric {
                    entrypoint("main", "com.example.ExampleMod")
                    entrypoint("main", "com.example.Kt", "kotlin")
                    clientMixin("examplemod.client.mixins.json")
                    accessWidener = "examplemod.accesswidener"
                    contact("discord", "https://discord.example")
                    custom("modmenu", mapOf("links" to mapOf("a" to "b"), "badges" to listOf("library"), "n" to 1))
                    depends("fabric-api")
                    depends("minecraft", "~1.21.1")
                }
                neoForge {
                    name = "Example (Neo)"
                    mixin("compat.mixins.json", listOf("jei"))
                    accessTransformer("META-INF/accesstransformer.cfg")
                    depends("neoforge", "[21.1,)")
                    modProperty("a.b", listOf(1, true))
                    bannerFile = "banner.png"
                }
                forge {
                    loaderVersion = "[47,)"
                    clientSideOnly = true
                    extraModKeys.put("customKey", "x")
                }
            }
            """;

    @TempDir
    Path dir;

    @BeforeEach
    void setUp() throws IOException {
        write("settings.gradle.kts", "rootProject.name = \"example\"");
    }

    @ParameterizedTest
    @ValueSource(strings = {"8.7", "9.9.0"})
    void generatesEveryFile(String gradle) throws IOException {
        write("build.gradle.kts", FULL);
        BuildResult result = runner("jar").withGradleVersion(gradle).build();

        JsonObject fabric = JsonParser.parseString(jar("fabric.mod.json")).getAsJsonObject();
        assertEquals("schemaVersion", fabric.keySet().iterator().next());
        assertEquals("examplemod", fabric.get("id").getAsString());
        assertEquals("1.2.3", fabric.get("version").getAsString());
        assertEquals("Example \"Mod\"", fabric.get("name").getAsString());
        assertEquals("Line one\nC:\\path é", fabric.get("description").getAsString());
        assertEquals("*", fabric.get("environment").getAsString());
        assertEquals("[\"Alice\",{\"name\":\"Bob\",\"contact\":{\"homepage\":\"https://bob.example\"}}]",
                fabric.get("authors").toString());
        assertEquals("https://discord.example", fabric.getAsJsonObject("contact").get("discord").getAsString());
        assertEquals("{\"main\":[\"com.example.ExampleMod\",{\"adapter\":\"kotlin\",\"value\":\"com.example.Kt\"}]}",
                fabric.get("entrypoints").toString());
        assertEquals("[\"examplemod.mixins.json\","
                + "{\"config\":\"examplemod.client.mixins.json\",\"environment\":\"client\"}]",
                fabric.get("mixins").toString());
        // The fabric block replaces the shared Minecraft range.
        assertEquals("{\"java\":\">=21\",\"fabric-api\":\"*\",\"minecraft\":\"~1.21.1\"}",
                fabric.get("depends").toString());
        assertEquals("{\"jei\":\"*\"}", fabric.get("suggests").toString());
        assertEquals("{\"badmod\":\"<2.0\"}", fabric.get("breaks").toString());
        assertEquals("{\"links\":{\"a\":\"b\"},\"badges\":[\"library\"],\"n\":1}",
                fabric.getAsJsonObject("custom").get("modmenu").toString());

        Config neo = new TomlParser().parse(jar("META-INF/neoforge.mods.toml"));
        assertEquals("javafml", neo.get("modLoader"));
        assertEquals("MIT", neo.get("license"));
        Config mod = neo.<List<Config>>get("mods").get(0);
        assertEquals("Example (Neo)", mod.get("displayName"));
        assertEquals("Line one\nC:\\path é", mod.get("description"));
        assertEquals("Alice, Bob", mod.get("authors"));
        assertEquals("Carol", mod.get("credits"));
        assertEquals("icon.png", mod.get("logoFile"));
        assertEquals("icon.png", mod.get("iconFile"));
        assertEquals("banner.png", mod.get("bannerFile"));
        List<Config> mixins = neo.get("mixins");
        assertEquals(2, mixins.size());
        assertEquals(List.of("jei"), mixins.get(1).get("requiredMods"));
        assertEquals("META-INF/accesstransformer.cfg",
                neo.<List<Config>>get("accessTransformers").get(0).get("file"));
        List<Config> dependencies = neo.get("dependencies.examplemod");
        assertEquals(List.of("minecraft", "jei", "badmod", "neoforge"),
                dependencies.stream().map(d -> d.<String>get("modId")).toList());
        assertEquals(List.of("required", "optional", "incompatible", "required"),
                dependencies.stream().map(d -> d.<String>get("type")).toList());
        assertEquals("[1.21,1.22)", dependencies.get(0).get("versionRange"));
        assertNull(dependencies.get(1).get("versionRange"));
        assertEquals("CLIENT", dependencies.get(1).get("side"));
        assertEquals("AFTER", dependencies.get(1).get("ordering"));
        assertEquals("(,2.0)", dependencies.get(2).get("versionRange"));
        assertEquals("It crashes", dependencies.get(2).get("reason"));
        assertEquals("[21,)", neo.get("features.examplemod.javaVersion"));
        assertEquals(List.of(1, true), neo.get(List.of("modproperties", "examplemod", "a.b")));

        Config forge = new TomlParser().parse(jar("META-INF/mods.toml"));
        assertEquals("[47,)", forge.get("loaderVersion"));
        assertEquals(true, forge.get("clientSideOnly"));
        assertEquals("x", forge.<List<Config>>get("mods").get(0).get("customKey"));
        dependencies = forge.get("dependencies.examplemod");
        assertEquals(List.of(true, false), dependencies.stream().map(d -> d.<Boolean>get("mandatory")).toList());
        assertNull(forge.get("mixins"));
        assertTrue(result.getOutput().contains("leaving out 'badmod'"), result.getOutput());
        try (JarFile jar = new JarFile(jarPath().toFile())) {
            assertEquals("examplemod.mixins.json",
                    jar.getManifest().getMainAttributes().getValue("MixinConfigs"));
        }
    }

    @Test
    void isIncrementalCacheableAndReusesTheConfigurationCache() throws IOException {
        write("build.gradle.kts", FULL);
        runner("jar", "--build-cache").build();
        BuildResult second = runner("jar", "--build-cache").build();
        assertTrue(second.getOutput().contains("Reusing configuration cache"), second.getOutput());
        assertEquals(TaskOutcome.UP_TO_DATE, second.task(":generateFabricModJson").getOutcome());

        runner("clean").build();
        assertEquals(TaskOutcome.FROM_CACHE,
                runner("jar", "--build-cache").build().task(":generateNeoForgeModsToml").getOutcome());

        write("build.gradle.kts", FULL.replace("1.2.3", "1.2.4"));
        assertEquals(TaskOutcome.SUCCESS, runner("jar").build().task(":generateFabricModJson").getOutcome());
        assertTrue(Files.readString(dir.resolve("build/generated/modAssembler/fabric/fabric.mod.json"))
                .contains("1.2.4"));
    }

    @Test
    void worksFromGroovyWithProvidersAndOnlyTheRequestedLoader() throws IOException {
        write("settings.gradle", "rootProject.name = 'example'");
        Files.delete(dir.resolve("settings.gradle.kts"));
        write("gradle.properties", "mc=1.21.1");
        write("build.gradle", "plugins { id '" + System.getProperty("pluginId") + "' }\n" + """
                modAssembler {
                    fabric {
                        clientOnly()
                        entrypoint 'client', 'com.example.Client'
                    }
                    // Declared after the loader block on purpose.
                    modId = 'example-mod'
                    depends 'minecraft', providers.gradleProperty('mc')
                }
                version = '2.0'
                """);
        runner("jar").build();
        JsonObject fabric = JsonParser.parseString(jar("fabric.mod.json")).getAsJsonObject();
        assertEquals("example-mod", fabric.get("id").getAsString());
        assertEquals("2.0", fabric.get("version").getAsString());
        assertEquals("client", fabric.get("environment").getAsString());
        assertEquals("{\"minecraft\":\">=1.21.1\"}", fabric.get("depends").toString());
        assertNull(jar("META-INF/neoforge.mods.toml"));
        assertNull(jar("META-INF/mods.toml"));
    }

    @Test
    void separatesSourceSets() throws IOException {
        write("build.gradle.kts", PLUGINS + """
                version = "1"
                val fabric by sourceSets.creating
                val neoforge by sourceSets.creating
                modAssembler {
                    modId = "example"
                    license("MIT")
                    fabric(fabric) { }
                    neoForge(neoforge) { }
                }
                """);
        runner("processFabricResources", "processNeoforgeResources", "processResources").build();
        assertTrue(Files.exists(dir.resolve("build/resources/fabric/fabric.mod.json")));
        assertFalse(Files.exists(dir.resolve("build/resources/fabric/META-INF")));
        assertTrue(Files.exists(dir.resolve("build/resources/neoforge/META-INF/neoforge.mods.toml")));
        assertFalse(Files.exists(dir.resolve("build/resources/main")));
    }

    @Test
    void registersWhatFletchingTableGenerates() throws IOException {
        write("settings.gradle.kts", """
                pluginManagement {
                    repositories {
                        maven("https://maven.kikugie.dev/releases")
                        gradlePluginPortal()
                    }
                }
                rootProject.name = "example"
                """);
        write("build.gradle.kts", """
                plugins {
                    id("%s")
                    id("dev.kikugie.fletching-table") version "0.2.0"
                    id("dev.kikugie.fletching-table.fabric") version "0.2.0"
                }
                repositories {
                    maven("https://maven.kikugie.dev/releases")
                    mavenCentral()
                }
                version = "1"
                val client by sourceSets.creating
                val neoforge by sourceSets.creating
                // Declared first on purpose. Fletching Table is only read once the script is done.
                modAssembler {
                    modId = "example"
                    license("MIT")
                    fabric { serverMixin("explicit.mixins.json") }
                    neoForge(neoforge) { }
                }
                fletchingTable {
                    mixins.configureEach { mixinAnnotationFqn = "com.example.Mixin" }
                    mixins.configure(sourceSets.main) {
                        mixin("example.mixins.json")
                        mixin("explicit.mixins.json", "explicit") { env("CLIENT") }
                    }
                    mixins.configure(client) { mixin("nested/client.mixins.json") { env("CLIENT") } }
                    mixins.configure(neoforge) { mixin("neoforge.mixins.json") { env("CLIENT") } }
                    fabric.configure(sourceSets.main) { }
                }
                """.formatted(System.getProperty("pluginId")));
        for (String config : List.of("main/resources/example", "main/resources/explicit",
                "client/resources/nested/client", "neoforge/resources/neoforge")) {
            write("src/" + config + ".mixins.json", "{\"package\": \"com.example." + config.length() + "\"}");
        }
        write("src/main/java/com/example/ExampleMod.java", """
                package com.example;
                @dev.kikugie.fletching_table.fabric.Entrypoint("main")
                public class ExampleMod { }
                """);
        BuildResult result = runner("jar", "processNeoforgeResources",
                "-Dorg.gradle.java.home=" + System.getProperty("java21Home")).build();

        JsonObject fabric = JsonParser.parseString(jar("fabric.mod.json")).getAsJsonObject();
        assertEquals("{\"main\":[\"com.example.ExampleMod\"]}", fabric.get("entrypoints").toString());
        String mixins = fabric.get("mixins").toString();
        assertTrue(mixins.contains("\"example.mixins.json\""), mixins);
        assertTrue(mixins.contains("{\"config\":\"nested/client.mixins.json\",\"environment\":\"client\"}"), mixins);
        // Declared by hand as well, which wins.
        assertTrue(mixins.contains("{\"config\":\"explicit.mixins.json\",\"environment\":\"server\"}"), mixins);
        assertFalse(mixins.contains("neoforge"), mixins);

        List<Config> neo = new TomlParser().parse(Files.readString(
                dir.resolve("build/resources/neoforge/META-INF/neoforge.mods.toml"))).get("mixins");
        assertTrue(neo.stream().anyMatch(mixin -> mixin.get("config").equals("neoforge.mixins.json")));
        assertFalse(result.getOutput().contains("cannot limit"), result.getOutput());
    }

    @Test
    void takesTheEnvironmentAsText() throws IOException {
        String script = PLUGINS + """
                version = "1"
                modAssembler {
                    modId = "example"
                    fabric { environment = "server" }
                }
                """;
        write("build.gradle.kts", script);
        runner("jar").build();
        assertEquals("server",
                JsonParser.parseString(jar("fabric.mod.json")).getAsJsonObject().get("environment").getAsString());

        write("build.gradle.kts", script.replace("server", "both"));
        String output = runner("jar").buildAndFail().getOutput();
        assertTrue(output.contains("environment 'both' is invalid"), output);
    }

    @Test
    void reportsEveryProblemAtOnce() throws IOException {
        write("build.gradle.kts", PLUGINS + """
                modAssembler {
                    modId = "example-mod"
                    forge { }
                }
                """);
        String output = runner("jar").buildAndFail().getOutput();
        assertTrue(output.contains("Cannot generate META-INF/mods.toml"), output);
        assertTrue(output.contains("modId 'example-mod' is invalid"), output);
        assertTrue(output.contains("version is not set"), output);
        assertTrue(output.contains("license is not set"), output);
        assertTrue(output.contains("loaderVersion is not set"), output);
    }

    private GradleRunner runner(String... arguments) {
        List<String> all = new ArrayList<>(List.of(arguments));
        all.add("--configuration-cache");
        all.add("--stacktrace");
        return GradleRunner.create().withProjectDir(dir.toFile()).withPluginClasspath().withArguments(all);
    }

    private void write(String name, String content) throws IOException {
        Path file = dir.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private Path jarPath() throws IOException {
        try (var files = Files.list(dir.resolve("build/libs"))) {
            return files.findFirst().orElseThrow();
        }
    }

    private String jar(String entry) throws IOException {
        try (JarFile jar = new JarFile(jarPath().toFile())) {
            var found = jar.getEntry(entry);
            return found == null ? null : new String(jar.getInputStream(found).readAllBytes(), "UTF-8");
        }
    }
}
