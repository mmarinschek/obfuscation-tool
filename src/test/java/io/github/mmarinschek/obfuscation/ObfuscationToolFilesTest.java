package io.github.mmarinschek.obfuscation;

import io.github.mmarinschek.obfuscation.api.FileContent;
import io.github.mmarinschek.obfuscation.api.ObfuscationConfig;
import io.github.mmarinschek.obfuscation.api.ObfuscationConfigs;
import io.github.mmarinschek.obfuscation.api.ObfuscationResult;
import io.github.mmarinschek.obfuscation.api.ObfuscationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ObfuscationToolFilesTest {

    private static final String PERSONS_JSON = "[{\"id\": 1, \"lastName\": \"Mustermann\"}]";

    @TempDir
    Path directory;

    private Path inputDirectory;
    private Path outputDirectory;

    @BeforeEach
    public void createDirectories() throws IOException {
        inputDirectory = Files.createDirectory(directory.resolve("input"));
        outputDirectory = directory.resolve("output");
    }

    private void inputFile(String fileName, String content) throws IOException {
        Path file = inputDirectory.resolve(fileName);
        Files.createDirectories(file.getParent());
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
    }

    private static ObfuscationConfigs lastNameConfig(String... fileNames) {
        ObfuscationConfigs configs = new ObfuscationConfigs("seed");
        for (String fileName : fileNames) {
            configs.addFileConfig(new ObfuscationConfig(fileName).obfuscate("lastName", ObfuscationType.LAST_NAME));
        }
        return configs;
    }

    @Test
    public void theResultOfObfuscateFiles_containsTheContentUnderTheConfiguredFileName() throws IOException {
        inputFile("persons.json", PERSONS_JSON);

        ObfuscationResult result = new ObfuscationTool(lastNameConfig("persons.json"))
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString());

        assertThat(result.getProcessedFiles()).containsExactly("persons.json");
        assertThat(result.getObfuscatedFileContents()).containsOnlyKeys("persons.json");
        FileContent obfuscated = result.getObfuscatedFileContents().get("persons.json");
        assertThat(obfuscated.getFileName()).isEqualTo("persons.json");
        assertThat(obfuscated.getFieldValueOfRow(0, "lastName")).isNotEqualTo("Mustermann");
    }

    @Test
    public void filesInSubdirectories_areWrittenToTheSameSubdirectoryOfTheOutput() throws IOException {
        inputFile("crm/persons.json", PERSONS_JSON);
        inputFile("billing/persons.json", "[{\"id\": 7, \"lastName\": \"Musterfrau\"}]");
        inputFile("billing/persons.csv", "id,lastName\n9,Beispielmann\n");

        new ObfuscationTool(lastNameConfig("crm/persons.json", "billing/persons.json", "billing/persons.csv"))
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString());

        FileContent crm = ObfuscationTool.readFileContent(outputDirectory.resolve("crm/persons.json").toString());
        FileContent billing = ObfuscationTool.readFileContent(outputDirectory.resolve("billing/persons.json").toString());
        assertThat(crm.getFieldValueOfRow(0, "id")).isEqualTo(1);
        assertThat(billing.getFieldValueOfRow(0, "id")).isEqualTo(7);
        assertThat(Files.readAllLines(outputDirectory.resolve("billing/persons.csv")).get(1)).startsWith("9,");
        assertThat(outputDirectory.resolve("persons.json")).doesNotExist();
    }

    @Test
    public void theInputDirectoryAsOutputDirectory_isRejected_andTheInputStaysAsItIs() throws IOException {
        inputFile("persons.json", PERSONS_JSON);
        ObfuscationTool tool = new ObfuscationTool(lastNameConfig("persons.json"));

        assertThatThrownBy(() -> tool.obfuscateFiles(inputDirectory.toString(), inputDirectory.toString()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("output directory");
        assertThatThrownBy(() -> tool.obfuscateFiles(inputDirectory.toString(), inputDirectory.resolve("../input").toString()))
            .isInstanceOf(IllegalArgumentException.class);

        assertThat(new String(Files.readAllBytes(inputDirectory.resolve("persons.json")), StandardCharsets.UTF_8))
            .isEqualTo(PERSONS_JSON);
    }

    @Test
    public void aFileNameThatPointsOutsideTheDirectories_isRejected_beforeAnythingIsWritten() throws IOException {
        inputFile("persons.json", PERSONS_JSON);
        inputFile("../outside.csv", "id,lastName\n1,Mustermann\n");
        ObfuscationTool tool = new ObfuscationTool(lastNameConfig("persons.json", "../outside.csv"));

        assertThatThrownBy(() -> tool.obfuscateFiles(inputDirectory.toString(), outputDirectory.toString()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("../outside.csv");

        assertThat(outputDirectory).doesNotExist();
        assertThat(new String(Files.readAllBytes(directory.resolve("outside.csv")), StandardCharsets.UTF_8))
            .isEqualTo("id,lastName\n1,Mustermann\n");
    }

    @Test
    public void numbersOfFieldsThatAreNotConfigured_areWrittenWithTheDigitsOfTheInput() throws IOException {
        inputFile("prices.json", "[{\"lastName\": \"Mustermann\", \"price\": 1.10, \"rate\": 0.1000, \"amount\": 100.00,"
            + " \"precise\": 1234567890.12345678901234567890, \"big\": 12345678901234567890, \"small\": 1e-7,"
            + " \"count\": 5, \"negative\": -0.50}]");

        new ObfuscationTool(lastNameConfig("prices.json")).obfuscateFiles(inputDirectory.toString(), outputDirectory.toString());

        String output = new String(Files.readAllBytes(outputDirectory.resolve("prices.json")), StandardCharsets.UTF_8);
        assertThat(output).contains(
            "\"price\" : 1.10,",
            "\"rate\" : 0.1000,",
            "\"amount\" : 100.00,",
            "\"precise\" : 1234567890.12345678901234567890,",
            "\"big\" : 12345678901234567890,",
            "\"small\" : 1E-7,",
            "\"count\" : 5,",
            "\"negative\" : -0.50");
        assertThat(output).doesNotContain("Mustermann");
    }

    @Test
    public void aDecimalStreetNumberAndZipCode_areReplacedByDecimals() throws IOException {
        inputFile("addresses.json", "[{\"streetNo\": 12.0, \"zip\": 4020.0}]");

        new ObfuscationTool(new ObfuscationConfigs("seed").addFileConfig(new ObfuscationConfig("addresses.json")
            .obfuscate("streetNo", ObfuscationType.STREET_NO)
            .obfuscate("zip", ObfuscationType.ZIP_CODE)))
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString());

        FileContent obfuscated = ObfuscationTool.readFileContent(outputDirectory.resolve("addresses.json").toString());
        assertThat(obfuscated.getFieldValueOfRow(0, "streetNo")).isInstanceOf(Number.class);
        assertThat(obfuscated.getFieldValueOfRow(0, "zip")).isInstanceOf(Number.class);
    }

    @Test
    public void theProgressMonitor_isToldEveryStep() throws IOException {
        inputFile("persons.json", PERSONS_JSON);
        List<String> steps = new ArrayList<>();
        ObfuscationProgressMonitor monitor = new ObfuscationProgressMonitor() {
            @Override
            public void obfuscationStarted() {
                steps.add("started");
            }

            @Override
            public void fileContentRead() {
                steps.add("read");
            }

            @Override
            public void filePreprocessed(String fileName) {
                steps.add("preprocessed " + fileName);
            }

            @Override
            public void obfuscatedFile(String fileName) {
                steps.add("obfuscated " + fileName);
            }

            @Override
            public void obfuscationFinished() {
                steps.add("finished");
            }
        };

        new ObfuscationTool(lastNameConfig("persons.json")).withProgressMonitor(monitor)
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString());

        assertThat(steps).containsExactly("started", "read", "preprocessed persons.json", "obfuscated persons.json", "finished");
    }

    @Test
    public void theLoggingProgressMonitor_doesNotChangeTheResult() throws IOException {
        inputFile("persons.json", PERSONS_JSON);

        new ObfuscationTool(lastNameConfig("persons.json")).withProgressMonitor(ObfuscationProgressMonitor.log())
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString());

        FileContent obfuscated = ObfuscationTool.readFileContent(outputDirectory.resolve("persons.json").toString());
        assertThat(obfuscated.getFieldValueOfRow(0, "lastName")).isNotEqualTo("Mustermann");
    }

    @Test
    public void theToolGivesTheConfigOfAFile() {
        assertThat(new ObfuscationTool(lastNameConfig("persons.json")).getFileConfig("persons.json").getFileName())
            .isEqualTo("persons.json");
    }

    @Test
    public void aConfigurationFileThatIsNoValidScript_isRejected() throws IOException {
        Path configuration = directory.resolve("config.groovy");
        Files.write(configuration, "new ObfuscationConfigs('seed'".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> ObfuscationTool.loadFromConfigFile(configuration.toString()))
            .isInstanceOf(RuntimeException.class).hasMessageContaining("Failed to load configuration");
    }

    @Test
    public void aJsonFileThatIsNoJson_isRejected_andNothingIsWritten() throws IOException {
        inputFile("persons.json", "id,lastName\n1,Mustermann\n");

        assertThatThrownBy(() -> new ObfuscationTool(lastNameConfig("persons.json"))
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString()))
            .isInstanceOf(UncheckedIOException.class).hasMessageContaining("Error reading file").hasMessageContaining("persons.json");
        assertThat(outputDirectory).doesNotExist();
    }

    @Test
    public void anOutputFileThatCannotBeWritten_failsTheRun() throws IOException {
        inputFile("persons.json", PERSONS_JSON);
        inputFile("persons.csv", "id,lastName\n1,Mustermann\n");
        Files.createDirectories(outputDirectory.resolve("persons.json"));
        Files.createDirectories(outputDirectory.resolve("persons.csv"));

        assertThatThrownBy(() -> new ObfuscationTool(lastNameConfig("persons.json"))
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString()))
            .isInstanceOf(UncheckedIOException.class).hasMessageContaining("Error writing file").hasMessageContaining("persons.json");
        assertThatThrownBy(() -> new ObfuscationTool(lastNameConfig("persons.csv"))
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString()))
            .isInstanceOf(UncheckedIOException.class).hasMessageContaining("Error writing file").hasMessageContaining("persons.csv");
    }

    @Test
    public void anOutputSubdirectoryThatCannotBeCreated_failsTheRun() throws IOException {
        inputFile("crm/persons.json", PERSONS_JSON);
        Files.createDirectories(outputDirectory);
        Files.write(outputDirectory.resolve("crm"), "a file, not a directory".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> new ObfuscationTool(lastNameConfig("crm/persons.json"))
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString()))
            .isInstanceOf(UncheckedIOException.class);
    }

    @Test
    public void aMissingOrEmptySeed_isRejectedWhenTheConfigurationIsCreated() {
        assertThatThrownBy(() -> new ObfuscationConfigs(null))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("seed");
        assertThatThrownBy(() -> new ObfuscationConfigs(""))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("seed");
    }
}
