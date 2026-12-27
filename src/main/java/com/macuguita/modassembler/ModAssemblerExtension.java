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

import com.macuguita.modassembler.internal.FletchingTable;
import com.macuguita.modassembler.internal.Problems;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.inject.Inject;
import org.gradle.api.Action;
import org.gradle.api.InvalidUserCodeException;
import org.gradle.api.Project;
import org.gradle.api.java.archives.Attributes;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.bundling.Jar;

/**
 * The {@code modAssembler} block. Shared metadata goes directly inside; a file is only generated for the loaders whose
 * block is present.
 */
public abstract class ModAssemblerExtension extends ModSpec {
    private final Project project;
    private final Map<Class<?>, Target<?>> targets = new HashMap<>();

    @Inject
    public ModAssemblerExtension(Project project) {
        this.project = project;
        getVersion().convention(project.provider(() -> String.valueOf(project.getVersion())));
        getDescription().convention(project.provider(project::getDescription));
    }

    /** Generates {@code fabric.mod.json} into the main source set. */
    public void fabric(Action<? super FabricSpec> action) {
        fabric(null, action);
    }

    /** Generates {@code fabric.mod.json} into the given source set. */
    public void fabric(SourceSet sourceSet, Action<? super FabricSpec> action) {
        action.execute(target(FabricSpec.class, sourceSet, "FabricModJson", "fabric"));
    }

    /** Generates {@code neoforge.mods.toml} into the main source set. */
    public void neoForge(Action<? super NeoForgeSpec> action) {
        neoForge(null, action);
    }

    /** Generates {@code neoforge.mods.toml} into the given source set. */
    public void neoForge(SourceSet sourceSet, Action<? super NeoForgeSpec> action) {
        action.execute(target(NeoForgeSpec.class, sourceSet, "NeoForgeModsToml", "neoforge"));
    }

    /** Generates {@code mods.toml} into the main source set. */
    public void forge(Action<? super ForgeSpec> action) {
        forge(null, action);
    }

    /** Generates {@code mods.toml} into the given source set. */
    public void forge(SourceSet sourceSet, Action<? super ForgeSpec> action) {
        action.execute(target(ForgeSpec.class, sourceSet, "ForgeModsToml", "forge"));
    }

    private <T extends ModSpec> T target(Class<T> type, SourceSet requested, String fileName, String directory) {
        Target<?> existing = targets.get(type);
        if (existing != null) {
            if (requested != null && !requested.getName().equals(existing.sourceSet().getName())) {
                throw new InvalidUserCodeException("The " + directory + " metadata already goes into the '"
                        + existing.sourceSet().getName() + "' source set");
            }
            return type.cast(existing.spec());
        }
        SourceSet sourceSet = requested != null ? requested
                : project.getExtensions().getByType(SourceSetContainer.class).getByName(SourceSet.MAIN_SOURCE_SET_NAME);
        T spec = project.getObjects().newInstance(type);
        addFromFletchingTable(spec, sourceSet);
        spec.inheritFrom(this);
        if (spec instanceof FabricSpec fabric) {
            fabric.getEnvironment().convention("*");
        }
        targets.put(type, new Target<>(spec, sourceSet));

        TaskProvider<GenerateModMetadata> task = project.getTasks().register(
                "generate" + fileName, GenerateModMetadata.class, t -> {
                    t.setGroup("mod assembler");
                    t.setDescription("Generates the " + directory + " mod metadata file.");
                    t.getSpec().set(spec);
                    t.getOutputDirectory().set(
                            project.getLayout().getBuildDirectory().dir("generated/modAssembler/" + directory));
                });
        sourceSet.getResources().srcDir(task.flatMap(GenerateModMetadata::getOutputDirectory));
        // ModDevGradle runs this task on IDE sync, so the file exists for runs started by the IDE.
        project.getTasks().matching(t -> t.getName().equals("neoForgeIdeSync")).configureEach(t -> t.dependsOn(task));
        if (spec instanceof ForgeSpec) {
            addMixinsToManifest(spec, sourceSet);
        }
        return spec;
    }

    /** Registers what Fletching Table generates, except in source sets that belong to another loader. */
    private void addFromFletchingTable(ModSpec spec, SourceSet sourceSet) {
        ListProperty<MixinConfig> mixins = project.getObjects().listProperty(MixinConfig.class);
        ListProperty<String> accessTransformers = project.getObjects().listProperty(String.class);
        spec.getMixins().addAll(mixins);
        if (spec instanceof NeoForgeSpec neoForge) {
            neoForge.getAccessTransformers().addAll(accessTransformers);
        }
        project.afterEvaluate(p -> {
            for (SourceSet candidate : p.getExtensions().getByType(SourceSetContainer.class)) {
                boolean otherLoader = !candidate.getName().equals(sourceSet.getName()) && targets.values().stream()
                        .anyMatch(target -> target.sourceSet().getName().equals(candidate.getName()));
                if (!otherLoader) {
                    for (MixinConfig mixin : FletchingTable.mixins(p, candidate)) {
                        // It already sorts the classes into "client" and "server", all the other loaders need.
                        mixins.add(spec instanceof FabricSpec ? mixin
                                : new MixinConfig(mixin.config(), Side.BOTH, mixin.requiredMods()));
                    }
                    accessTransformers.addAll(FletchingTable.accessTransformers(p, candidate));
                }
            }
        });
    }

    /** Forge finds mixin configs through the jar manifest instead of mods.toml. */
    private void addMixinsToManifest(ModSpec spec, SourceSet sourceSet) {
        project.afterEvaluate(p -> {
            List<MixinConfig> mixins = Problems.distinct(spec.getMixins().get());
            if (mixins.isEmpty()) {
                return;
            }
            String configs = mixins.stream().map(MixinConfig::config).collect(Collectors.joining(","));
            p.getTasks().withType(Jar.class).matching(jar -> jar.getName().equals(sourceSet.getJarTaskName()))
                    .configureEach(jar -> {
                        Attributes attributes = jar.getManifest().getAttributes();
                        if (!attributes.containsKey("MixinConfigs")) {
                            attributes.put("MixinConfigs", configs);
                        }
                    });
        });
    }

    private record Target<T extends ModSpec>(T spec, SourceSet sourceSet) {
    }
}
