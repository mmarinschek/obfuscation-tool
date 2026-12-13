package io.github.mmarinschek.obfuscation.api;

import java.nio.file.Path;

public interface FileFormat {

    FileContent read(Path file);

    void write(FileContent fileContent, Path file);
}
