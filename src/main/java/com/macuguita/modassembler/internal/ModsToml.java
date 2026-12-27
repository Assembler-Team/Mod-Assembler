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
import com.macuguita.modassembler.ForgeSpec;
import com.macuguita.modassembler.MixinConfig;
import com.macuguita.modassembler.ModsTomlSpec;
import com.macuguita.modassembler.NeoForgeSpec;
import com.macuguita.modassembler.Person;
import com.macuguita.modassembler.Side;
import com.macuguita.modassembler.VersionRange;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Renders {@code neoforge.mods.toml} and {@code mods.toml}. */
public final class ModsToml {
    private ModsToml() {
    }

    public static String render(ModsTomlSpec spec, Consumer<String> warnings) {
        String file = spec.getFilePath().get();
        NeoForgeSpec neoForge = spec instanceof NeoForgeSpec s ? s : null;
        ForgeSpec forge = spec instanceof ForgeSpec s ? s : null;
        check(spec, forge != null, file);

        String id = spec.getModId().get();
        TomlWriter toml = new TomlWriter()
                .put("modLoader", spec.getModLoader().get())
                .put("loaderVersion", spec.getLoaderVersion().map(ModsToml::range).getOrNull())
                .put("license", String.join(", ", spec.getLicenses().get()))
                .put("issueTrackerURL", spec.getIssues().getOrNull())
                .put("showAsResourcePack", spec.getShowAsResourcePack().getOrNull())
                .put("showAsDataPack", spec.getShowAsDataPack().getOrNull());
        if (forge != null) {
            toml.put("clientSideOnly", forge.getClientSideOnly().getOrNull());
        }
        toml.putAll(spec.getExtraRootKeys().get());

        toml.arrayTable("mods")
                .put("modId", id)
                .put("version", spec.getVersion().get())
                .put("displayName", spec.getName().getOrNull())
                .put("description", spec.getDescription().getOrNull())
                .put("authors", names(spec.getAuthors().get()))
                .put("credits", names(spec.getContributors().get()))
                .put("displayURL", spec.getHomepage().getOrNull())
                .put("updateJSONURL", spec.getUpdateJsonUrl().getOrNull())
                .put("logoFile", spec.getLogoFile().getOrNull())
                .put("logoBlur", spec.getLogoBlur().getOrNull());
        if (neoForge != null) {
            toml.put("iconFile", neoForge.getIconFile().getOrNull())
                    .put("bannerFile", neoForge.getBannerFile().getOrNull())
                    .put("enumExtensions", neoForge.getEnumExtensions().getOrNull())
                    .put("featureFlags", neoForge.getFeatureFlags().getOrNull());
        } else {
            toml.put("displayTest", forge.getDisplayTest().getOrNull());
        }
        toml.putAll(spec.getExtraModKeys().get());

        if (neoForge != null) {
            for (MixinConfig mixin : Problems.distinct(spec.getMixins().get())) {
                toml.arrayTable("mixins").put("config", mixin.config());
                if (!mixin.requiredMods().isEmpty()) {
                    toml.put("requiredMods", mixin.requiredMods());
                }
                if (mixin.side() != Side.BOTH) {
                    warnings.accept(file + ": NeoForge cannot limit " + mixin.config() + " to one side. Make sure its"
                            + " mixins are listed under \"client\" or \"server\" in the config itself.");
                }
            }
            for (String path : new LinkedHashSet<>(neoForge.getAccessTransformers().get())) {
                toml.arrayTable("accessTransformers").put("file", path);
            }
        }

        for (Dependency dependency : Problems.resolve(spec.getDependencies().get())) {
            DependencyKind kind = dependency.kind();
            if (forge != null && (kind == DependencyKind.BREAKS || kind == DependencyKind.CONFLICTS)) {
                warnings.accept(file + ": Forge cannot declare incompatible mods, leaving out '"
                        + dependency.modId() + "'.");
                continue;
            }
            toml.arrayTable("dependencies", id).put("modId", dependency.modId());
            if (forge != null) {
                toml.put("mandatory", kind == DependencyKind.DEPENDS);
            } else {
                toml.put("type", switch (kind) {
                    case DEPENDS -> "required";
                    case RECOMMENDS, SUGGESTS -> "optional";
                    case CONFLICTS -> "discouraged";
                    case BREAKS -> "incompatible";
                });
                toml.put("reason", dependency.reason().isEmpty() ? null : dependency.reason());
            }
            toml.put("versionRange", dependency.versions().isAny() ? null : dependency.versions().toMaven())
                    .put("ordering", dependency.ordering())
                    .put("side", dependency.side());
        }

        Map<String, String> features = new LinkedHashMap<>();
        if (spec.getJavaVersion().isPresent()) {
            features.put("javaVersion", "[" + spec.getJavaVersion().get() + ",)");
        }
        features.putAll(spec.getFeatures().get());
        if (!features.isEmpty()) {
            toml.table("features", id).putAll(features);
        }
        if (!spec.getModProperties().get().isEmpty()) {
            toml.table("modproperties", id).putAll(spec.getModProperties().get());
        }
        return toml.toString();
    }

    private static void check(ModsTomlSpec spec, boolean forge, String file) {
        Problems problems = new Problems(file);
        String loader = forge ? "Forge" : "NeoForge";
        String block = forge ? "forge" : "neoForge";
        problems.checkCommon(spec, "[a-z][a-z0-9_]{1,63}",
                loader + " allows 2 to 64 lowercase letters, digits or _, starting with a letter. "
                        + "Set a different modId in the " + block + " block if Fabric needs to keep this one");
        String version = spec.getVersion().getOrNull();
        if (version != null && !version.equals("unspecified") && !version.isBlank()
                && !Character.isDigit(version.charAt(0))) {
            problems.add("version '" + version + "' is invalid: " + loader + " needs it to start with a digit");
        }
        if (spec.getLicenses().get().isEmpty()) {
            problems.add("license is not set, and " + loader
                    + " refuses mods without one. Add for example license(\"MIT\")");
        }
        if (forge && !spec.getLoaderVersion().isPresent()) {
            problems.add("loaderVersion is not set. Use the major Forge version, for example \"[47,)\"");
        }
        problems.throwIfAny();
    }

    private static String range(String versions) {
        return VersionRange.parse(versions).toMaven();
    }

    private static String names(List<Person> people) {
        return people.isEmpty() ? null : people.stream().map(Person::name).collect(Collectors.joining(", "));
    }
}
