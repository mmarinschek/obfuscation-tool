package io.github.mmarinschek.obfuscation;

import io.github.mmarinschek.obfuscation.api.*;
import io.github.mmarinschek.obfuscation.api.ObfuscationConfig.ObfuscationPreprocessor;
import groovy.lang.GroovyShell;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class ObfuscationTool {

    private final ObfuscationConfigs obfuscationConfigs;
    private final MultiFileObfuscator multiFileObfuscator;
    private ObfuscationProgressMonitor progressMonitor = ObfuscationProgressMonitor.doNothing();

    public ObfuscationTool(ObfuscationConfigs obfuscationConfigs) {
        this.obfuscationConfigs = obfuscationConfigs;
        this.multiFileObfuscator = new MultiFileObfuscator();
    }

    public ObfuscationResult obfuscateFiles(String inputDirectory, String outputDirectory) {
        Collection<String> configuredFiles = obfuscationConfigs.getAllConfiguredFiles();
        assertOutputIsNotTheInput(Paths.get(inputDirectory), Paths.get(outputDirectory));
        for (String fileName : configuredFiles) {
            fileInside(inputDirectory, fileName);
            fileInside(outputDirectory, fileName);
        }

        Map<String, FileContent> fileContentMap = new LinkedHashMap<>();

        progressMonitor.obfuscationStarted();

        //first, read in all fileContents
        for (String fileName : configuredFiles) {
            FileContent fileContent = formatOf(fileName).read(fileInside(inputDirectory, fileName)).named(fileName);
            fileContentMap.put(fileName, fileContent);
        }

        progressMonitor.fileContentRead();

        ObfuscationResult obfuscationResult = obfuscateInMemory(fileContentMap);

        writeObfuscatedFiles(obfuscationResult, outputDirectory);

        progressMonitor.obfuscationFinished();

        return obfuscationResult;
    }

    private void writeObfuscatedFiles(ObfuscationResult obfuscationResult, String outputDirectory) {
        for(String fileName : obfuscationResult.getObfuscatedFileContents().keySet()) {
            writeFileContent(obfuscationResult.getObfuscatedFileContents().get(fileName), outputDirectory);
            progressMonitor.obfuscatedFile(fileName);
        }
    }

    public ObfuscationResult obfuscateInMemory(Map<String, FileContent> fileContentMap) {

        ObfuscationMappedValueRegister register = new ObfuscationMappedValueRegister();
        List<String> processedFiles = new ArrayList<>(fileContentMap.keySet());

        for (String fileName : fileContentMap.keySet()) {
            assertConfiguredFieldsExist(obfuscationConfigs.getConfigForFile(fileName), fileContentMap.get(fileName));
        }

        // First, execute preprocessors step by step (important to do this sequentially...)
        for(String fileName : fileContentMap.keySet()) {
            FileContent fileContent = fileContentMap.get(fileName);
            ObfuscationConfig config = obfuscationConfigs.getConfigForFile(fileName);
            for(ObfuscationPreprocessor preprocessor : config.getPreprocessors()) {
                ObfuscationContext context = new ObfuscationContext(register,
                    obfuscationConfigs.getHashSeed(), obfuscationConfigs.isAssertTypeFits(), config.getIdFieldName(),
                    new SharedObfuscationState(), obfuscationConfigs.getCountries());

                for (Map<String, Object> singleEntry : fileContent.getContent()) {
                    preprocessor.preprocess(singleEntry, context);
                }
            }
            progressMonitor.filePreprocessed(fileName);
        }

        // Build list of files to obfuscate
        List<MultiFileObfuscator.FileToObfuscate> filesToObfuscate = new ArrayList<>();
        for (String fileName : fileContentMap.keySet()) {
            FileContent fileContent = fileContentMap.get(fileName);
            ObfuscationConfig config = obfuscationConfigs.getConfigForFile(fileName);
            filesToObfuscate.add(new MultiFileObfuscator.FileToObfuscate(config, fileContent));
        }

        // Delegate two-phase obfuscation to MultiFileObfuscator
        Map<String, FileContent> obfuscatedFiles = multiFileObfuscator.obfuscateAll(
            filesToObfuscate, register, obfuscationConfigs.getHashSeed(), obfuscationConfigs.isAssertTypeFits(),
            obfuscationConfigs.getCountries());

        return new ObfuscationResult(register, processedFiles, new LinkedHashMap<>(obfuscatedFiles));
    }

    /**
     * A file with a header (CSV) must contain every configured field. Otherwise a wrong field name in the
     * configuration would leave the original values in the output.
     */
    private static void assertConfiguredFieldsExist(ObfuscationConfig config, FileContent fileContent) {
        List<String> fieldNames = fileContent.getFieldNames();
        if (fieldNames.isEmpty()) {
            return;
        }
        Set<String> configuredFields = new LinkedHashSet<>();
        config.getFieldMappings().forEach(mapping -> configuredFields.add(mapping.getField()));
        config.getCountryFrom().ifPresent(configuredFields::add);
        configuredFields.removeAll(fieldNames);
        if (!configuredFields.isEmpty()) {
            throw new IllegalArgumentException("File " + fileContent.getFileName() + " has no column for the configured fields "
                + configuredFields + ". Columns of the file: " + fieldNames);
        }
    }

    private FileFormat formatOf(String fileName) {
        return fileName.toLowerCase(Locale.ROOT).endsWith(".csv")
            ? new CsvFileFormat(obfuscationConfigs.getCsvSettings())
            : new JsonFileFormat();
    }

    public static FileContent readFileContent(String filePath) {
        return new JsonFileFormat().read(Paths.get(filePath));
    }

    private static void assertOutputIsNotTheInput(Path inputDirectory, Path outputDirectory) {
        if (inputDirectory.toAbsolutePath().normalize().equals(outputDirectory.toAbsolutePath().normalize())) {
            throw new IllegalArgumentException("the output directory must not be the input directory, "
                + "the original files would be overwritten: " + outputDirectory);
        }
    }

    private static Path fileInside(String directory, String fileName) {
        Path normalizedDirectory = Paths.get(directory).toAbsolutePath().normalize();
        Path file = normalizedDirectory.resolve(fileName).normalize();
        if (!file.startsWith(normalizedDirectory)) {
            throw new IllegalArgumentException("the file " + fileName + " is not inside the directory " + directory);
        }
        return file;
    }

    /**
     * Writes the content to its file name below the output directory, including subdirectories of the name.
     */
    public void writeFileContent(FileContent fileContent, String outputDir) {
        Path outputFile = fileInside(outputDir, fileContent.getFileName());
        try {
            Files.createDirectories(outputFile.getParent());
            formatOf(fileContent.getFileName()).write(fileContent, outputFile);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static ObfuscationTool loadFromConfigFile(String configFilePath) {
        try {
            GroovyShell shell = new GroovyShell();
            ObfuscationConfigs configs = (ObfuscationConfigs) shell.evaluate(new File(configFilePath));
            return new ObfuscationTool(configs);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load configuration from Groovy script", e);
        }
    }

    @SuppressWarnings("unused")
    public ObfuscationConfig getFileConfig(String fileName) {
        return obfuscationConfigs.getConfigForFile(fileName);
    }

    public ObfuscationTool withProgressMonitor(ObfuscationProgressMonitor progressMonitor) {
        this.progressMonitor = Objects.requireNonNull(progressMonitor, "progressMonitor");
        return this;
    }
}
