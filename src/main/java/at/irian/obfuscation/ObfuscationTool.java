package at.irian.obfuscation;

import at.irian.obfuscation.api.*;
import at.irian.obfuscation.api.ObfuscationConfig.ObfuscationPreprocessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import groovy.lang.GroovyShell;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ObfuscationTool {

    private final ObfuscationConfigs obfuscationConfigs;
    private final MultiFileObfuscator multiFileObfuscator;
    private ObfuscationProgressMonitor progressMonitor = ObfuscationProgressMonitor.doNothing();
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public ObfuscationTool(ObfuscationConfigs obfuscationConfigs) {
        this.obfuscationConfigs = obfuscationConfigs;
        this.multiFileObfuscator = new MultiFileObfuscator();
    }

    public ObfuscationResult obfuscateFiles(String inputDirectory, String outputDirectory) {
        Collection<String> configuredFiles = obfuscationConfigs.getAllConfiguredFiles();

        Map<String, FileContent> fileContentMap = new LinkedHashMap<>();

        progressMonitor.obfuscationStarted();

        //first, read in all fileContents
        for (String fileName : configuredFiles) {
            String inputFilePath = Paths.get(inputDirectory, fileName).toString();
            FileContent fileContent = readFileContent(inputFilePath);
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

    public static FileContent readFileContent(String filePath) {
        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> content = objectMapper.readValue(new File(filePath), List.class);
            return new FileContent(filePath, content);
        } catch (IOException e) {
            throw new RuntimeException("Error reading file: " + filePath, e);
        }
    }

    public void writeFileContent(FileContent fileContent, String outputDir) {
        try {
            String fileName = Paths.get(fileContent.getFileName()).getFileName().toString();
            Path outputFile = Paths.get(outputDir, fileName);
            Files.createDirectories(Paths.get(outputDir));
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(outputFile.toFile(), fileContent.getContent());
        } catch (IOException e) {
            throw new RuntimeException(e);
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
