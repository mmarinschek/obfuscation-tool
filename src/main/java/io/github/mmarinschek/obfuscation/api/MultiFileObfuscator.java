package io.github.mmarinschek.obfuscation.api;

import java.util.*;

public class MultiFileObfuscator {

    private final FileContentObfuscator fileContentObfuscator = new FileContentObfuscator();

    public Map<String, FileContent> obfuscateAll(List<FileToObfuscate> filesToObfuscate) {
        return obfuscateAll(filesToObfuscate, new ObfuscationMappedValueRegister(), "seed", true, Country.ALL);
    }

    public Map<String, FileContent> obfuscateAll(List<FileToObfuscate> filesToObfuscate,
                                                  ObfuscationMappedValueRegister register,
                                                  String hashSeed, boolean assertTypeFits,
                                                  List<Country> defaultCountries) {
        SharedObfuscationState sharedState = new SharedObfuscationState();
        Map<String, FileContent> results = new LinkedHashMap<>();

        // Phase 1: Calculate max lengths for ALL files
        for (FileToObfuscate file : filesToObfuscate) {
            ObfuscationContext ctx = new ObfuscationContext(
                register, hashSeed, assertTypeFits,
                file.config().getIdFieldName(), sharedState, defaultCountries);
            fileContentObfuscator.calculateMaxLengths(file.config(), ctx, file.fileContent());
        }

        // Phase 2: Obfuscate
        for (FileToObfuscate file : filesToObfuscate) {
            ObfuscationContext ctx = new ObfuscationContext(
                register, hashSeed, assertTypeFits,
                file.config().getIdFieldName(), sharedState, defaultCountries);
            FileContent result = fileContentObfuscator.obfuscate(file.config(), ctx, file.fileContent());
            results.put(file.fileContent().getFileName(), result);
        }

        return results;
    }

    public static class FileToObfuscate {
        private final ObfuscationConfig config;
        private final FileContent fileContent;

        public FileToObfuscate(ObfuscationConfig config, FileContent fileContent) {
            this.config = Objects.requireNonNull(config);
            this.fileContent = Objects.requireNonNull(fileContent);
        }

        public ObfuscationConfig config() { return config; }
        public FileContent fileContent() { return fileContent; }
    }
}
