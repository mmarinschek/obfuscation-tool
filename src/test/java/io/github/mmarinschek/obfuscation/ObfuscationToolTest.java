package io.github.mmarinschek.obfuscation;

import io.github.mmarinschek.obfuscation.api.FileContent;
import io.github.mmarinschek.obfuscation.api.ObfuscationMappedValues;
import io.github.mmarinschek.obfuscation.api.ObfuscationResult;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class ObfuscationToolTest {

    Logger log = LoggerFactory.getLogger(ObfuscationToolTest.class);

    @Test
    public void testObfuscateFiles() throws IOException {

        Path configPath = Paths.get("src/test/resources/testObfuscationConfigs.groovy");
        ObfuscationTool obfuscationTool = ObfuscationTool.loadFromConfigFile(configPath.toString());

        String inputDirectory = "src/test/resources/testinput";
        String outputDirectory = "src/test/resources/testoutput";

        Path outputDirPath = Paths.get(outputDirectory);
        deleteOutputFilesIfExisting(outputDirPath);

        ObfuscationResult result = obfuscationTool.obfuscateFiles(inputDirectory, outputDirectory);

        log.info("Processed files : {} to directory : {}", result.getProcessedFiles(), outputDirectory);

        assertThat(result.getProcessedFiles())
            .containsExactly("inputFile1.json", "inputFile2.json", "inputFile3.json");

        Path outputFile1Path = Paths.get(outputDirectory, "inputFile1.json");
        Path outputFile2Path = Paths.get(outputDirectory, "inputFile2.json");

        assertThat(Files.exists(outputFile1Path)).isTrue();
        assertThat(Files.exists(outputFile2Path)).isTrue();

        verifyObfuscatedFile(inputDirectory, outputDirectory, "inputFile1.json", new StandardAssertions(), (orig, obfu) -> {
            assertThat(obfu.getFieldValueOfRow(0, "discount"))
                .isEqualTo(1000);
            assertThat(obfu.getFieldValueOfRow(1, "discount"))
                .isEqualTo("1323042");
            assertThat(obfu.getFieldValueOfRow(2, "discount"))
                .isEqualTo(3000);
        });

        verifyObfuscatedFile(inputDirectory, outputDirectory, "inputFile2.json", new StandardAssertions(),
            (originalContent, obfuscatedContent) -> assertThat(getLast(originalContent.getContent()).get("discount")).isNull());

        verifyObfuscatedFile(inputDirectory, outputDirectory, "inputFile3.json",
            (originalContent, obfu) -> {
                assertThat(obfu.getFieldValueOfRow(0, "contactType")).isEqualTo("TEL");
                String obfuTel = obfu.getFieldValueOfRow(0, "value").toString();
                assertThat(obfuTel).startsWith("+");
                assertThat(obfuTel.substring(1)).containsOnlyDigits();
                assertThat(originalContent.getFieldValueOfRow(0, "value")).isNotEqualTo(obfuTel);

                assertThat(obfu.getFieldValueOfRow(1, "contactType")).isEqualTo("FAX");
                String obfuFax = obfu.getFieldValueOfRow(1, "value").toString();
                assertThat(obfuFax).startsWith("+");
                assertThat(obfuFax.substring(1)).containsOnlyDigits();
                assertThat(originalContent.getFieldValueOfRow(1, "value")).isNotEqualTo(obfuFax);

                assertThat(obfu.getFieldValueOfRow(2, "contactType")).isEqualTo("EMAIL");
                String obfuMail = obfu.getFieldValueOfRow(2, "value").toString();
                assertThat(obfuMail).doesNotStartWith("+");
                assertThat(originalContent.getFieldValueOfRow(2, "value")).isNotEqualTo(obfuMail);
            });

        ObfuscationMappedValues obfuscationMappedValues =
            result.getRegister().getMappedValues("IdToCompanyName");

        assertThat(obfuscationMappedValues).isNotNull();
        assertThat(obfuscationMappedValues.getRegisteredValue(1)).isEqualTo("Example Is a really nice Corp GmbH");
        assertThat(obfuscationMappedValues.getRegisteredValue(2)).isEqualTo("Sample With a really long name Incorporated Ltd");
        assertThat(obfuscationMappedValues.getRegisteredValue(3)).isEqualTo("BoA");

        deleteOutputFilesIfExisting(outputDirPath);
    }

    private Map<String, Object> getLast(List<Map<String, Object>> content) {
        return content.get(content.size()-1);
    }

    private static void deleteOutputFilesIfExisting(Path outputDirPath) throws IOException {
        if (Files.exists(outputDirPath)) {
            try (var paths = Files.walk(outputDirPath)) {
                paths.filter(Files::isRegularFile)
                        .map(Path::toFile)
                        .forEach(file -> {
                            if (!file.delete()) {
                                throw new RuntimeException("Failed to delete existing test output file: " + file.getAbsolutePath());
                            }
                        });
            }
        }
    }

    public interface FileAssertions {
        void assertFileContent(FileContent originalContent, FileContent obfuscatedFileContent);
    }

    private void verifyObfuscatedFile(String inputDirectory, String outputDirectory, String fileName, FileAssertions... fileAssertions) {
        Path inputFilePath = Paths.get(inputDirectory, fileName);
        Path outputFilePath = Paths.get(outputDirectory, fileName);

        assertThat(outputFilePath).exists().isRegularFile();

        FileContent originalFileContent = ObfuscationTool.readFileContent(inputFilePath.toString());
        FileContent obfuscatedFileContent = ObfuscationTool.readFileContent(outputFilePath.toString());

        List<Map<String, Object>> originalContent = originalFileContent.getContent();
        List<Map<String, Object>> obfuscatedContent = obfuscatedFileContent.getContent();

        assertThat(obfuscatedContent).hasSize(originalContent.size());

        for (FileAssertions fileAssertion : fileAssertions) {
            fileAssertion.assertFileContent(originalFileContent, obfuscatedFileContent);
        }
    }

    private static class StandardAssertions implements FileAssertions {
        @Override
        public void assertFileContent(FileContent originalContent, FileContent obfuscatedFileContent) {
            assertThat(obfuscatedFileContent.getContent()).allSatisfy(obfuscatedEntry -> assertThat(obfuscatedEntry).containsKeys("id", "firstName", "lastName", "email", "companyName"));

            for (int i = 0; i < originalContent.getContent().size(); i++) {
                Map<String, Object> originalEntry = originalContent.getContent().get(i);
                Map<String, Object> obfuscatedEntry = obfuscatedFileContent.getContent().get(i);

                assertThat(obfuscatedEntry.get("id")).isEqualTo(originalEntry.get("id"));

                assertThat(obfuscatedEntry.get("firstName")).isNotEqualTo(originalEntry.get("firstName"))
                    .isNotNull();
                assertThat(obfuscatedEntry.get("lastName")).isNotEqualTo(originalEntry.get("lastName"))
                    .isNotNull();
                assertThat(obfuscatedEntry.get("email")).isNotEqualTo(originalEntry.get("email"))
                    .isNotNull();
                assertThat(obfuscatedEntry.get("companyName")).isNotEqualTo(originalEntry.get("companyName"))
                    .isNotNull();
                assertThat(obfuscatedEntry.get("username")).isNotEqualTo(originalEntry.get("username"))
                    .isNotNull();
            }
        }
    }
}
