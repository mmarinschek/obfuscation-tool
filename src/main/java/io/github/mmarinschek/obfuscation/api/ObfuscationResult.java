package io.github.mmarinschek.obfuscation.api;

import jakarta.annotation.Nonnull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ObfuscationResult {
    private final ObfuscationMappedValueRegister register;
    private final List<String> processedFiles;
    private final LinkedHashMap<String, FileContent> obfuscatedFileContents;

    public ObfuscationResult(@Nonnull ObfuscationMappedValueRegister register, @Nonnull List<String> processedFiles, @Nonnull LinkedHashMap<String, FileContent> obfuscatedFileContents) {
        this.register = Objects.requireNonNull(register, "register");
        this.processedFiles = Objects.requireNonNull(processedFiles, "processedFiles");
        this.obfuscatedFileContents = Objects.requireNonNull(obfuscatedFileContents, "obfuscatedFileContents");
    }

    public ObfuscationMappedValueRegister getRegister() {
        return register;
    }

    public List<String> getProcessedFiles() {
        return processedFiles;
    }

    public Map<String, FileContent> getObfuscatedFileContents() {
        return obfuscatedFileContents;
    }

}
