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

import com.macuguita.modassembler.MixinConfig;
import com.macuguita.modassembler.Side;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.file.FileSystemLocation;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.SourceSet;

/**
 * Finds out what the Fletching Table plugin adds to a source set.
 *
 * <p>Uses reflection because its classes are not visible from this plugin when the two are applied in different
 * places, such as a settings plugin and a project. Only reads configuration: its tasks depend on the generated metadata,
 * so depending on their output would be a cycle.
 */
public final class FletchingTable {
    private FletchingTable() {
    }

    /** The mixin configs registered with {@code fletchingTable.mixins}. */
    public static List<MixinConfig> mixins(Project project, SourceSet sourceSet) {
        List<MixinConfig> result = new ArrayList<>();
        Task task = task(project, sourceSet.getTaskName("generate", "MixinConfig"));
        if (task != null) {
            Path root = path(get(task, "getSharedOutputDirectory"));
            for (Object descriptor : ((Map<?, ?>) get(task, "getMixinConfigs")).values()) {
                // An internal Kotlin property, so the name ends with the module name.
                String config = relative(root, path(get(descriptor, "getOutput")));
                String environment = String.valueOf(get(descriptor, "getEnvironment"));
                Side side = switch (environment) {
                    case "CLIENT" -> Side.CLIENT;
                    case "SERVER" -> Side.SERVER;
                    default -> Side.BOTH;
                };
                result.add(new MixinConfig(config, side, List.of()));
            }
        }
        return result;
    }

    /** The access transformers created with {@code fletchingTable.neoforge}. */
    public static List<String> accessTransformers(Project project, SourceSet sourceSet) {
        Task task = task(project, sourceSet.getTaskName("generate", "AccessTransformers"));
        return task == null ? List.of() : List.of((String) get(task, "getAtPath"));
    }

    private static Task task(Project project, String name) {
        boolean present = project.getExtensions().findByName("fletchingTable") != null
                && project.getTasks().getNames().contains(name);
        return present ? project.getTasks().getByName(name) : null;
    }

    private static Object get(Object target, String getter) {
        for (Method method : target.getClass().getMethods()) {
            boolean matches = method.getName().equals(getter) || method.getName().startsWith(getter + "$");
            if (matches && method.getParameterCount() == 0 && Provider.class.isAssignableFrom(method.getReturnType())) {
                try {
                    return ((Provider<?>) method.invoke(target)).getOrNull();
                } catch (ReflectiveOperationException e) {
                    throw unsupported(getter, e);
                }
            }
        }
        throw unsupported(getter, null);
    }

    private static GradleException unsupported(String getter, Exception cause) {
        return new GradleException("This version of Fletching Table is not supported by Mod Assembler: "
                + getter + " is not available. Please report it, with the version you use.", cause);
    }

    private static Path path(Object location) {
        return ((FileSystemLocation) location).getAsFile().toPath();
    }

    private static String relative(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }
}
