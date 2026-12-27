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

import com.macuguita.modassembler.internal.FabricModJson;
import com.macuguita.modassembler.internal.ModsToml;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.inject.Inject;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.FileSystemOperations;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Nested;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.TaskAction;

/** Writes the metadata file for one loader. */
@CacheableTask
public abstract class GenerateModMetadata extends DefaultTask {
    /** What to write. The type decides which file is generated. */
    @Nested
    public abstract Property<ModSpec> getSpec();

    /** A resources root that will only contain the generated file. */
    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();

    @Inject
    protected abstract FileSystemOperations getFileSystemOperations();

    @TaskAction
    void generate() throws IOException {
        ModSpec spec = getSpec().get();
        String path;
        String content;
        if (spec instanceof FabricSpec fabric) {
            path = "fabric.mod.json";
            content = FabricModJson.render(fabric);
        } else if (spec instanceof ModsTomlSpec toml) {
            path = toml.getFilePath().get();
            content = ModsToml.render(toml, getLogger()::warn);
        } else {
            throw new IllegalStateException("Unsupported spec " + spec.getClass().getName());
        }
        getFileSystemOperations().delete(delete -> delete.delete(getOutputDirectory()));
        Path file = getOutputDirectory().get().file(path).getAsFile().toPath();
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }
}
