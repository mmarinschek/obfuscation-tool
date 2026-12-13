package io.github.mmarinschek.obfuscation;

import io.github.mmarinschek.obfuscation.api.Country;
import io.github.mmarinschek.obfuscation.api.CsvFileFormat;
import io.github.mmarinschek.obfuscation.api.CsvSettings;
import io.github.mmarinschek.obfuscation.api.FieldMapping;
import io.github.mmarinschek.obfuscation.api.FileContent;
import io.github.mmarinschek.obfuscation.api.ObfuParam;
import io.github.mmarinschek.obfuscation.api.ObfuscationConfig;
import io.github.mmarinschek.obfuscation.api.ObfuscationConfigs;
import io.github.mmarinschek.obfuscation.api.ObfuscationResult;
import io.github.mmarinschek.obfuscation.api.ObfuscationType;
import groovy.lang.Closure;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class CsvObfuscationToolTest {

    private static final String PERSONS = String.join("\n",
        "id,firstName,lastName,email,username,note",
        "1,Maximilian,Mustermann,maximilian.mustermann@example-company.com,mmustermann,\"keeps, this\"",
        "2,Katharina,Musterfrau,katharina.musterfrau@example-company.com,kmusterfrau,",
        "3,Sebastian,Beispielmann,sebastian.beispielmann@other-company.org,sbeispielmann,\"He said \"\"hi\"\"\"",
        "");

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
        Files.write(inputDirectory.resolve(fileName), content.getBytes(StandardCharsets.UTF_8));
    }

    private String outputText(String fileName) throws IOException {
        return new String(Files.readAllBytes(outputDirectory.resolve(fileName)), StandardCharsets.UTF_8);
    }

    private FileContent output(String fileName) {
        return output(fileName, new CsvSettings());
    }

    private FileContent output(String fileName, CsvSettings settings) {
        return new CsvFileFormat(settings).read(outputDirectory.resolve(fileName));
    }

    private ObfuscationResult obfuscate(ObfuscationConfigs configs) {
        return new ObfuscationTool(configs).obfuscateFiles(inputDirectory.toString(), outputDirectory.toString());
    }

    private static ObfuscationConfig personsConfig(String fileName) {
        return new ObfuscationConfig(fileName)
            .obfuscate("firstName", ObfuscationType.FIRST_NAME)
            .obfuscate("lastName", ObfuscationType.LAST_NAME)
            .obfuscate("email", ObfuscationType.EMAIL)
            .obfuscate("username", ObfuscationType.USERNAME);
    }

    private static List<Object> column(FileContent content, String fieldName) {
        return content.getContent().stream().map(row -> row.get(fieldName)).collect(Collectors.toList());
    }

    @Test
    public void configuredColumnsAreReplaced_allOtherColumnsStayAsTheyAre() throws IOException {
        inputFile("persons.csv", PERSONS);

        ObfuscationResult result = obfuscate(new ObfuscationConfigs("seed").addFileConfig(personsConfig("persons.csv")));

        assertThat(result.getProcessedFiles()).containsExactly("persons.csv");
        FileContent obfuscated = output("persons.csv");
        assertThat(obfuscated.getFieldNames()).containsExactly("id", "firstName", "lastName", "email", "username", "note");
        assertThat(column(obfuscated, "id")).containsExactly("1", "2", "3");
        assertThat(column(obfuscated, "note")).containsExactly("keeps, this", null, "He said \"hi\"");
        assertThat(column(obfuscated, "firstName")).doesNotContainNull()
            .doesNotContain("Maximilian", "Katharina", "Sebastian");
        assertThat(column(obfuscated, "lastName")).doesNotContainNull()
            .doesNotContain("Mustermann", "Musterfrau", "Beispielmann");
        assertThat(column(obfuscated, "email")).allSatisfy(email -> assertThat(email.toString()).contains("@"));
        assertThat(column(obfuscated, "username")).allSatisfy(username -> assertThat(username.toString()).hasSize(20));
    }

    @Test
    public void theOutputContainsNoOriginalValueOfAConfiguredColumn() throws IOException {
        inputFile("persons.csv", PERSONS);

        obfuscate(new ObfuscationConfigs("seed").addFileConfig(personsConfig("persons.csv")));

        assertThat(outputText("persons.csv").toLowerCase()).doesNotContain(
            "maximilian", "katharina", "sebastian", "mustermann", "musterfrau", "beispielmann",
            "example-company", "other-company");
    }

    @Test
    public void theOutputHasTheHeaderAndTheRowCountOfTheInput() throws IOException {
        inputFile("persons.csv", PERSONS);

        obfuscate(new ObfuscationConfigs("seed").addFileConfig(personsConfig("persons.csv")));

        String[] lines = outputText("persons.csv").split("\n");
        assertThat(lines).hasSize(4);
        assertThat(lines[0]).isEqualTo("id,firstName,lastName,email,username,note");
        assertThat(lines[1]).startsWith("1,").endsWith(",\"keeps, this\"");
        assertThat(lines[2]).startsWith("2,").endsWith(",");
        assertThat(lines[3]).startsWith("3,").endsWith(",\"He said \"\"hi\"\"\"");
    }

    @Test
    public void aFileListedWithoutMappings_isCopiedWithTheSameContent() throws IOException {
        inputFile("persons.csv", PERSONS);

        obfuscate(new ObfuscationConfigs("seed").addFileConfig(new ObfuscationConfig("persons.csv")));

        assertThat(outputText("persons.csv")).isEqualTo(PERSONS);
    }

    @Test
    public void twoRunsWithTheSameSeed_writeTheSameFile_anotherSeedWritesAnotherFile() throws IOException {
        inputFile("persons.csv", PERSONS);

        obfuscate(new ObfuscationConfigs("seed").addFileConfig(personsConfig("persons.csv")));
        String firstRun = outputText("persons.csv");
        obfuscate(new ObfuscationConfigs("seed").addFileConfig(personsConfig("persons.csv")));
        String secondRun = outputText("persons.csv");
        obfuscate(new ObfuscationConfigs("other seed").addFileConfig(personsConfig("persons.csv")));
        String runWithOtherSeed = outputText("persons.csv");

        assertThat(secondRun).isEqualTo(firstRun);
        assertThat(runWithOtherSeed).isNotEqualTo(firstRun);
    }

    @Test
    public void theSameValueGetsTheSameReplacement_inTwoCsvFiles() throws IOException {
        inputFile("customers.csv", "id,lastName\n1,Mustermann\n2,Musterfrau\n");
        inputFile("suppliers.csv", "supplierNo,lastName,region\nS1,Musterfrau,West\nS2,Mustermann,East\n");

        obfuscate(new ObfuscationConfigs("seed")
            .addFileConfig(new ObfuscationConfig("customers.csv").obfuscate("lastName", ObfuscationType.LAST_NAME))
            .addFileConfig(new ObfuscationConfig("suppliers.csv").obfuscate("lastName", ObfuscationType.LAST_NAME)));

        FileContent customers = output("customers.csv");
        FileContent suppliers = output("suppliers.csv");
        assertThat(suppliers.getFieldValueOfRow(1, "lastName")).isEqualTo(customers.getFieldValueOfRow(0, "lastName"));
        assertThat(suppliers.getFieldValueOfRow(0, "lastName")).isEqualTo(customers.getFieldValueOfRow(1, "lastName"));
        assertThat(customers.getFieldValueOfRow(0, "lastName")).isNotEqualTo(customers.getFieldValueOfRow(1, "lastName"));
    }

    @Test
    public void theSameValueGetsTheSameReplacement_inACsvFileAndAJsonFile() throws IOException {
        inputFile("customers.csv", "id,firstName,lastName,phone\n1,Maximilian,Mustermann,+43732123456789\n");
        inputFile("customers.json",
            "[{\"id\": 1, \"firstName\": \"Maximilian\", \"lastName\": \"Mustermann\", \"phone\": \"+43732123456789\"}]");

        obfuscate(new ObfuscationConfigs("seed")
            .addFileConfig(customerConfig("customers.csv"))
            .addFileConfig(customerConfig("customers.json")));

        FileContent csv = output("customers.csv");
        FileContent json = ObfuscationTool.readFileContent(outputDirectory.resolve("customers.json").toString());
        assertThat(csv.getFieldValueOfRow(0, "firstName")).isEqualTo(json.getFieldValueOfRow(0, "firstName"))
            .isNotEqualTo("Maximilian");
        assertThat(csv.getFieldValueOfRow(0, "lastName")).isEqualTo(json.getFieldValueOfRow(0, "lastName"))
            .isNotEqualTo("Mustermann");
        assertThat(csv.getFieldValueOfRow(0, "phone")).isEqualTo(json.getFieldValueOfRow(0, "phone"))
            .isNotEqualTo("+43732123456789");
        assertThat(json.getFieldValueOfRow(0, "id")).isEqualTo(1);
        assertThat(csv.getFieldValueOfRow(0, "id")).isEqualTo("1");
    }

    private static ObfuscationConfig customerConfig(String fileName) {
        return new ObfuscationConfig(fileName)
            .obfuscate("firstName", ObfuscationType.FIRST_NAME)
            .obfuscate("lastName", ObfuscationType.LAST_NAME)
            .obfuscate("phone", ObfuscationType.TEL_NUMBER);
    }

    @Test
    public void aReplacementIsNotLongerThanTheLongestOriginalValueOfTheColumn() throws IOException {
        String rows = IntStream.range(0, 200).mapToObj(i -> i + ",Li" + (char) ('a' + i % 26) + (i % 2 == 0 ? "x" : ""))
            .collect(Collectors.joining("\n"));
        inputFile("persons.csv", "id,lastName\n" + rows + "\n");

        obfuscate(new ObfuscationConfigs("seed")
            .addFileConfig(new ObfuscationConfig("persons.csv").obfuscate("lastName", ObfuscationType.LAST_NAME)));

        assertThat(column(output("persons.csv"), "lastName")).hasSize(200)
            .allSatisfy(lastName -> assertThat(lastName.toString()).hasSizeBetween(1, 4));
    }

    @Test
    public void anEmptyCellStaysEmpty() throws IOException {
        inputFile("persons.csv", "id,firstName,lastName\n1,,Mustermann\n2,Katharina,\"\"\n,,\n");

        obfuscate(new ObfuscationConfigs("seed").addFileConfig(new ObfuscationConfig("persons.csv")
            .obfuscate("firstName", ObfuscationType.FIRST_NAME)
            .obfuscate("lastName", ObfuscationType.LAST_NAME)));

        FileContent obfuscated = output("persons.csv");
        assertThat(obfuscated.getFieldValueOfRow(0, "firstName")).isNull();
        assertThat(obfuscated.getFieldValueOfRow(0, "lastName")).isNotNull().isNotEqualTo("Mustermann");
        assertThat(obfuscated.getFieldValueOfRow(1, "firstName")).isNotNull().isNotEqualTo("Katharina");
        assertThat(obfuscated.getFieldValueOfRow(1, "lastName")).isNull();
        assertThat(outputText("persons.csv")).endsWith("\n,,\n");
    }

    @Test
    public void aFileWithOnlyAHeader_isWrittenWithOnlyTheHeader() throws IOException {
        inputFile("persons.csv", "id,firstName,lastName\n");

        obfuscate(new ObfuscationConfigs("seed").addFileConfig(new ObfuscationConfig("persons.csv")
            .obfuscate("firstName", ObfuscationType.FIRST_NAME)));

        assertThat(outputText("persons.csv")).isEqualTo("id,firstName,lastName\n");
    }

    @Test
    public void addressColumnsOfARow_useTheConfiguredCountry_andStayText() throws IOException {
        inputFile("addresses.csv", String.join("\n",
            "id,street,streetNo,zip,city,country,phone",
            "1,Landstraße,12,04020,Klagenfurt am Wörthersee,AT,+43732123456789",
            "2,Hauptplatz,7,08010,Sankt Pölten an der Traisen,AT,+43316123456789",
            ""));

        obfuscate(new ObfuscationConfigs("seed").withCountries(Country.CH)
            .addFileConfig(addressConfig()));

        FileContent obfuscated = output("addresses.csv");
        for (int row = 0; row < 2; row++) {
            assertThat(Country.CH.getCities()).contains(obfuscated.getFieldValueOfRow(row, "city").toString());
            assertThat(obfuscated.getFieldValueOfRow(row, "zip")).asString().matches("\\d{4}");
            assertThat(obfuscated.getFieldValueOfRow(row, "streetNo")).asString().matches("\\d{3}");
            assertThat(obfuscated.getFieldValueOfRow(row, "country")).isEqualTo("CH");
            assertThat(obfuscated.getFieldValueOfRow(row, "phone")).asString().matches("\\+41\\d{12}");
            assertThat(obfuscated.getFieldValueOfRow(row, "street")).asString().isNotIn("Landstraße", "Hauptplatz");
        }
    }

    @Test
    public void aZipCodeWithLeadingZeros_keepsAllDigitsOfTheCountryFormat() throws IOException {
        String rows = IntStream.range(0, 300).mapToObj(i -> i + ",0" + (1000 + i)).collect(Collectors.joining("\n"));
        inputFile("addresses.csv", "id,zip\n" + rows + "\n");

        obfuscate(new ObfuscationConfigs("seed").withCountries(Country.DE)
            .addFileConfig(new ObfuscationConfig("addresses.csv").obfuscate("zip", ObfuscationType.ZIP_CODE)));

        List<Object> zipCodes = column(output("addresses.csv"), "zip");
        assertThat(zipCodes).hasSize(300).allSatisfy(zip -> assertThat(zip.toString()).matches("\\d{5}"));
        assertThat(zipCodes).anySatisfy(zip -> assertThat(zip.toString()).startsWith("0"));
    }

    private static ObfuscationConfig addressConfig() {
        return new ObfuscationConfig("addresses.csv")
            .obfuscate("street", ObfuscationType.STREET_NAME)
            .obfuscate("streetNo", ObfuscationType.STREET_NO)
            .obfuscate("zip", ObfuscationType.ZIP_CODE)
            .obfuscate("city", ObfuscationType.CITY_NAME)
            .obfuscate("country", ObfuscationType.COUNTRY_CODE)
            .obfuscate("phone", ObfuscationType.TEL_NUMBER);
    }

    @Test
    public void aConfiguredFieldThatIsNotAColumnOfTheFile_isRejected() throws IOException {
        inputFile("persons.csv", PERSONS);
        ObfuscationConfigs configs = new ObfuscationConfigs("seed").addFileConfig(new ObfuscationConfig("persons.csv")
            .obfuscate("firstName", ObfuscationType.FIRST_NAME)
            .obfuscate("lastname", ObfuscationType.LAST_NAME)
            .obfuscate("surname", ObfuscationType.LAST_NAME));

        assertThatThrownBy(() -> obfuscate(configs))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("persons.csv")
            .hasMessageContaining("[lastname, surname]")
            .hasMessageContaining("lastName");
        assertThat(outputDirectory).doesNotExist();
    }

    @Test
    public void aCountryFromFieldThatIsNotAColumnOfTheFile_isRejected() throws IOException {
        inputFile("addresses.csv", "id,city\n1,Linz\n");
        ObfuscationConfigs configs = new ObfuscationConfigs("seed").addFileConfig(new ObfuscationConfig("addresses.csv")
            .countryFrom("town")
            .obfuscate("city", ObfuscationType.CITY_NAME));

        assertThatThrownBy(() -> obfuscate(configs))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("[town]");
    }

    @Test
    public void aMissingInputFile_isRejected() {
        ObfuscationConfigs configs = new ObfuscationConfigs("seed").addFileConfig(personsConfig("persons.csv"));

        assertThatThrownBy(() -> obfuscate(configs))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("persons.csv");
    }

    @Test
    public void theFileExtensionIsNotCaseSensitive() throws IOException {
        inputFile("PERSONS.CSV", "id,lastName\n1,Mustermann\n");

        obfuscate(new ObfuscationConfigs("seed")
            .addFileConfig(new ObfuscationConfig("PERSONS.CSV").obfuscate("lastName", ObfuscationType.LAST_NAME)));

        FileContent obfuscated = output("PERSONS.CSV");
        assertThat(obfuscated.getFieldNames()).containsExactly("id", "lastName");
        assertThat(obfuscated.getFieldValueOfRow(0, "lastName")).isNotNull().isNotEqualTo("Mustermann");
    }

    @Test
    public void csvSettingsOfTheConfiguration_areUsedForReadingAndWriting() throws IOException {
        CsvSettings settings = new CsvSettings().withDelimiter(";").withCharset(StandardCharsets.ISO_8859_1)
            .withLineSeparator("\r\n").withQuoteAllValues(true).withByteOrderMark(false);
        Files.write(inputDirectory.resolve("persons.csv"),
            "id;lastName;remark\r\n1;Mustermann;Größe, Maß\r\n".getBytes(StandardCharsets.ISO_8859_1));

        obfuscate(new ObfuscationConfigs("seed").withCsvSettings(settings)
            .addFileConfig(new ObfuscationConfig("persons.csv").obfuscate("lastName", ObfuscationType.LAST_NAME)));

        String text = new String(Files.readAllBytes(outputDirectory.resolve("persons.csv")), StandardCharsets.ISO_8859_1);
        String lastName = output("persons.csv", settings).getFieldValueOfRow(0, "lastName").toString();
        assertThat(lastName).isNotEqualTo("Mustermann");
        assertThat(text).isEqualTo("\"id\";\"lastName\";\"remark\"\r\n\"1\";\"" + lastName + "\";\"Größe, Maß\"\r\n");
    }

    @Test
    public void aFixedReplacementMustBeText_unlessTheTypeCheckIsSwitchedOff() throws IOException {
        inputFile("persons.csv", "id,salary\n1,5000\n");
        ObfuscationConfig config = new ObfuscationConfig("persons.csv")
            .obfuscate(new FieldMapping("salary", ObfuscationType.FIXED).withParam(ObfuParam.fixedReplacement, 1000));

        assertThatThrownBy(() -> obfuscate(new ObfuscationConfigs("seed").addFileConfig(config)))
            .isInstanceOf(IllegalStateException.class);

        obfuscate(new ObfuscationConfigs("seed").withAssertTypeFits(false).addFileConfig(config));

        assertThat(outputText("persons.csv")).isEqualTo("id,salary\n1,1000\n");
    }

    private static final String CONTACTS = "id,contactType,value\n1,1,+43732123456789\n2,2,https://www.example.org\n";

    private static Closure<Boolean> contactTypeIs(Object contactType) {
        return new Closure<>(null) {
            @Override
            public Boolean call(Object... args) {
                return contactType.equals(((Map<?, ?>) args[0]).get("contactType"));
            }
        };
    }

    private static ObfuscationConfigs phoneOfContactType(Object contactType) {
        return new ObfuscationConfigs("seed").addFileConfig(new ObfuscationConfig("contacts.csv")
            .obfuscate(new FieldMapping("value", ObfuscationType.TEL_NUMBER).setApplyIf(contactTypeIs(contactType)))
            .obfuscate(new FieldMapping("value", ObfuscationType.NONE).setApplyIf(contactTypeIs("2"))));
    }

    @Test
    public void aConditionOnText_selectsTheRowsThatAreReplaced() throws IOException {
        inputFile("contacts.csv", CONTACTS);

        obfuscate(phoneOfContactType("1"));

        assertThat(column(output("contacts.csv"), "value")).doesNotContain("+43732123456789")
            .contains("https://www.example.org");
    }

    @Test
    public void aRowWithAValueThatMatchesNoConditionOfItsField_isRejected_withoutTheValueInTheMessage() throws IOException {
        inputFile("contacts.csv", CONTACTS + "3,3,+43316987654321\n");

        assertThatThrownBy(() -> obfuscate(phoneOfContactType("1")))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("contacts.csv")
            .hasMessageContaining("row 3")
            .hasMessageContaining("value")
            .hasMessageContaining("NONE")
            .satisfies(e -> assertThat(e.getMessage()).doesNotContain("+43316987654321"));
        assertThat(outputDirectory).doesNotExist();
    }

    @Test
    public void aRowWithoutAValue_needsNoMatchingCondition() throws IOException {
        inputFile("contacts.csv", CONTACTS + "3,3,\n");

        obfuscate(phoneOfContactType("1"));

        assertThat(output("contacts.csv").getFieldValueOfRow(2, "value")).isNull();
    }

    @Test
    public void aFieldWithAMappingWithoutCondition_needsNoFurtherMatch() throws IOException {
        inputFile("contacts.csv", CONTACTS);

        obfuscate(new ObfuscationConfigs("seed").addFileConfig(new ObfuscationConfig("contacts.csv")
            .obfuscate(new FieldMapping("value", ObfuscationType.FIXED).withParam(ObfuParam.fixedReplacement, "removed"))
            .obfuscate(new FieldMapping("value", ObfuscationType.TEL_NUMBER).setApplyIf(contactTypeIs("1")))));

        assertThat(output("contacts.csv").getFieldValueOfRow(0, "value")).asString().startsWith("+");
        assertThat(output("contacts.csv").getFieldValueOfRow(1, "value")).isEqualTo("removed");
    }

    @Test
    public void aConditionThatMatchesNoRowOfTheFile_isRejected() throws IOException {
        inputFile("contacts.csv", CONTACTS);

        assertThatThrownBy(() -> obfuscate(phoneOfContactType(1)))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("contacts.csv")
            .hasMessageContaining("value")
            .hasMessageContaining("TEL_NUMBER");
        assertThat(outputDirectory).doesNotExist();
    }

    @Test
    public void aConditionThatMatchesNoRow_isAccepted_whenTheMappingAllowsIt() throws IOException {
        inputFile("contacts.csv", CONTACTS);

        obfuscate(new ObfuscationConfigs("seed").addFileConfig(new ObfuscationConfig("contacts.csv")
            .obfuscate(new FieldMapping("value", ObfuscationType.TEL_NUMBER).setApplyIf(contactTypeIs("FAX")).mayMatchNoRow())
            .obfuscate(new FieldMapping("value", ObfuscationType.NONE).setApplyIf(contactTypeIs("1")))
            .obfuscate(new FieldMapping("value", ObfuscationType.NONE).setApplyIf(contactTypeIs("2")))));

        assertThat(outputText("contacts.csv")).isEqualTo(CONTACTS);
    }

    @Test
    public void aConditionOnAFileWithoutRows_isAccepted() throws IOException {
        inputFile("contacts.csv", "id,contactType,value\n");

        obfuscate(phoneOfContactType("1"));

        assertThat(outputText("contacts.csv")).isEqualTo("id,contactType,value\n");
    }

    @Test
    public void aFileThatIsNotInTheConfiguredCharset_isRejected_andTheMessageNamesTheCharset() throws IOException {
        Files.write(inputDirectory.resolve("persons.csv"), "id,lastName\n1,Größinger\n".getBytes(StandardCharsets.ISO_8859_1));
        ObfuscationConfigs configs = new ObfuscationConfigs("seed")
            .addFileConfig(new ObfuscationConfig("persons.csv").obfuscate("lastName", ObfuscationType.LAST_NAME));

        assertThatThrownBy(() -> obfuscate(configs))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("persons.csv")
            .hasMessageContaining("UTF-8")
            .hasMessageContaining("withCharset");
        assertThat(outputDirectory).doesNotExist();
    }

    @Test
    public void aWrongCharsetFarInsideALargeFile_isRejectedWithTheSameMessage() throws IOException {
        String rows = IntStream.range(0, 5000).mapToObj(i -> i + ",Mustermann").collect(Collectors.joining("\n"));
        Files.write(inputDirectory.resolve("persons.csv"),
            ("id,lastName\n" + rows + "\n5000,Größinger\n").getBytes(StandardCharsets.ISO_8859_1));
        ObfuscationConfigs configs = new ObfuscationConfigs("seed")
            .addFileConfig(new ObfuscationConfig("persons.csv").obfuscate("lastName", ObfuscationType.LAST_NAME));

        assertThatThrownBy(() -> obfuscate(configs))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("UTF-8")
            .hasMessageContaining("withCharset");
    }

    @Test
    public void aCellWithOnlySpaces_isAValueAndIsReplaced() throws IOException {
        inputFile("persons.csv", "id,lastName\n1,Mustermann\n2,   \n");

        obfuscate(new ObfuscationConfigs("seed")
            .addFileConfig(new ObfuscationConfig("persons.csv").obfuscate("lastName", ObfuscationType.LAST_NAME)));

        assertThat(output("persons.csv").getFieldValueOfRow(1, "lastName")).asString().isNotBlank();
    }

    @Test
    public void theEmailOfARow_usesTheReplacedNamesOfThatRow() throws IOException {
        inputFile("persons.csv", PERSONS);

        obfuscate(new ObfuscationConfigs("seed").addFileConfig(personsConfig("persons.csv").withIdFieldName("id")));

        FileContent obfuscated = output("persons.csv");
        for (int row = 0; row < 3; row++) {
            String firstName = obfuscated.getFieldValueOfRow(row, "firstName").toString().toLowerCase();
            String lastName = obfuscated.getFieldValueOfRow(row, "lastName").toString().toLowerCase();
            assertThat(obfuscated.getFieldValueOfRow(row, "email")).asString().startsWith(firstName + "." + lastName + "@");
        }
    }

    @Test
    public void theSameEmailInTwoRows_isRejected_twoRowsWithoutEmailAreAccepted() throws IOException {
        ObfuscationConfigs configs = new ObfuscationConfigs("seed")
            .addFileConfig(new ObfuscationConfig("persons.csv").obfuscate("email", ObfuscationType.EMAIL));

        inputFile("persons.csv", "id,email\n1,max@example.com\n2,max@example.com\n");
        assertThatThrownBy(() -> obfuscate(configs)).isInstanceOf(IllegalStateException.class);

        inputFile("persons.csv", "id,email\n1,\n2,\n3,max@example.com\n");
        obfuscate(configs);
        assertThat(column(output("persons.csv"), "email")).startsWith(null, null).doesNotContain("max@example.com");
    }

    @Test
    public void numbersAndPatterns_inAGroovyConfiguration_giveTheSameReplacementInCsvAndJson() throws IOException {
        inputFile("staff.csv", "customerNo,salary,bonus\nKD-000017,43500.50,1200\nKD-000018,99000.00,300\n");
        inputFile("staff.json", "[{\"customerNo\": \"KD-000017\", \"salary\": 43500.50, \"bonus\": 1200}]");
        Path configuration = directory.resolve("config.groovy");
        Files.write(configuration, String.join("\n",
            "import io.github.mmarinschek.obfuscation.api.*",
            "def staff = { fileName -> new ObfuscationConfig(fileName)",
            "    .obfuscate(new FieldMapping('customerNo', ObfuscationType.PATTERN).withPattern('KD-######'))",
            "    .obfuscate(new FieldMapping('salary', ObfuscationType.NUMBER).within(0, 30000, 60000, 100000.5))",
            "    .obfuscate(new FieldMapping('bonus', ObfuscationType.NUMBER)) }",
            "new ObfuscationConfigs('seed').addFileConfig(staff('staff.csv')).addFileConfig(staff('staff.json'))",
            "").getBytes(StandardCharsets.UTF_8));

        ObfuscationTool.loadFromConfigFile(configuration.toString())
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString());

        FileContent csv = output("staff.csv");
        assertThat(column(csv, "customerNo")).allSatisfy(no -> assertThat(no.toString()).matches("KD-\\d{6}"))
            .doesNotContain("KD-000017", "KD-000018");
        assertThat(new BigDecimal(csv.getFieldValueOfRow(0, "salary").toString()))
            .isBetween(new BigDecimal("30000.00"), new BigDecimal("59999.99"));
        assertThat(new BigDecimal(csv.getFieldValueOfRow(1, "salary").toString()))
            .isBetween(new BigDecimal("60000.00"), new BigDecimal("100000.50"));
        assertThat(csv.getFieldValueOfRow(0, "salary")).asString().matches("\\d{5}\\.\\d{2}");
        assertThat(csv.getFieldValueOfRow(0, "bonus")).asString().matches("[1-9]\\d{3}");
        assertThat(csv.getFieldValueOfRow(1, "bonus")).asString().matches("[1-9]\\d{2}");

        String json = new String(Files.readAllBytes(outputDirectory.resolve("staff.json")), StandardCharsets.UTF_8);
        assertThat(json).contains(
            "\"customerNo\" : \"" + csv.getFieldValueOfRow(0, "customerNo") + "\"",
            "\"salary\" : " + csv.getFieldValueOfRow(0, "salary") + ",",
            "\"bonus\" : " + csv.getFieldValueOfRow(0, "bonus"));
    }

    @Test
    public void partsOfATextWithTypesPerGroup_inAGroovyConfiguration_matchTheColumnsOfAnotherCsvFile() throws IOException {
        inputFile("persons.csv", "customerNo,lastName\nKD-000017,Mustermann\nKD-000018,Li\n");
        inputFile("notes.csv", "id,remark\n1,\"customer KD-000017, call Mustermann back\"\n2,no customer here\n"
            + "3,\"customer KD-000018, call Li back\"\n");
        Path configuration = directory.resolve("config.groovy");
        Files.write(configuration, String.join("\n",
            "import io.github.mmarinschek.obfuscation.api.*",
            "def customerNo = { new FieldMapping('customerNo', ObfuscationType.PATTERN).withPattern('KD-######') }",
            "def lastName = { new FieldMapping('lastName', ObfuscationType.LAST_NAME) }",
            "new ObfuscationConfigs('seed')",
            "    .addFileConfig(new ObfuscationConfig('notes.csv')",
            "        .obfuscate(new FieldMapping('remark', ObfuscationType.REGEX_REPLACE)",
            "            .withRegex('customer (\\\\S+), call (\\\\S+) back')",
            "            .group(1, customerNo()).group(2, lastName())))",
            "    .addFileConfig(new ObfuscationConfig('persons.csv').obfuscate(customerNo()).obfuscate(lastName()))",
            "").getBytes(StandardCharsets.UTF_8));

        ObfuscationTool.loadFromConfigFile(configuration.toString())
            .obfuscateFiles(inputDirectory.toString(), outputDirectory.toString());

        FileContent persons = output("persons.csv");
        FileContent notes = output("notes.csv");
        assertThat(column(persons, "customerNo")).allSatisfy(no -> assertThat(no.toString()).matches("KD-\\d{6}"))
            .doesNotContain("KD-000017", "KD-000018");
        assertThat(column(persons, "lastName")).doesNotContain("Mustermann");
        assertThat(column(notes, "remark")).containsExactly(
            "customer " + persons.getFieldValueOfRow(0, "customerNo") + ", call " + persons.getFieldValueOfRow(0, "lastName") + " back",
            "no customer here",
            "customer " + persons.getFieldValueOfRow(1, "customerNo") + ", call " + persons.getFieldValueOfRow(1, "lastName") + " back");
    }

    @Test
    public void aNumberFieldWithTextInACsvFile_isRejected() throws IOException {
        inputFile("staff.csv", "id,salary\n1,43500\n2,n/a\n");
        ObfuscationConfigs configs = new ObfuscationConfigs("seed").addFileConfig(new ObfuscationConfig("staff.csv")
            .obfuscate(new FieldMapping("salary", ObfuscationType.NUMBER)));

        assertThatThrownBy(() -> obfuscate(configs))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("salary");
        assertThat(outputDirectory).doesNotExist();
    }

    @Test
    public void inMemory_theFieldNamesOfTheInputAreKept() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", "1");
        row.put("lastName", "Mustermann");
        FileContent input = new FileContent("persons.csv", List.of("id", "lastName"), List.of(row));

        ObfuscationResult result = new ObfuscationTool(new ObfuscationConfigs("seed")
            .addFileConfig(new ObfuscationConfig("persons.csv").obfuscate("lastName", ObfuscationType.LAST_NAME)))
            .obfuscateInMemory(Map.of("persons.csv", input));

        FileContent obfuscated = result.getObfuscatedFileContents().get("persons.csv");
        assertThat(obfuscated.getFieldNames()).containsExactly("id", "lastName");
        assertThat(obfuscated.getFieldValueOfRow(0, "lastName")).isNotEqualTo("Mustermann");
    }

    @Test
    public void groovyConfiguration_withConditionsPreprocessorsAndSemicolons() throws IOException {
        ObfuscationTool tool = ObfuscationTool.loadFromConfigFile("src/test/resources/csvObfuscationConfigs.groovy");
        CsvSettings semicolon = new CsvSettings().withDelimiter(";");

        ObfuscationResult result = tool.obfuscateFiles("src/test/resources/csvinput", outputDirectory.toString());

        assertThat(result.getProcessedFiles()).containsExactly("customers.csv", "orders.csv", "contacts.csv");

        FileContent customers = output("customers.csv", semicolon);
        assertThat(customers.getFieldNames()).containsExactly("id", "companyName", "contactLastName", "tier");
        assertThat(column(customers, "tier")).containsExactly("GOLD", "SILVER", "GOLD");
        assertThat(column(customers, "companyName")).doesNotContainNull()
            .doesNotContain("Mustermann Maschinenbau GmbH", "Musterfrau Handels AG", "Beispiel & Söhne OG");

        FileContent orders = output("orders.csv", semicolon);
        assertThat(column(orders, "orderNo")).containsExactly("A-100", "A-101", "A-102");
        assertThat(column(orders, "customerTier")).containsExactly("GOLD", "GOLD", "GOLD");
        assertThat(column(orders, "remark")).containsExactly("deliver; ring twice", null, "none");
        assertThat(orders.getFieldValueOfRow(0, "contactLastName"))
            .isEqualTo(customers.getFieldValueOfRow(0, "contactLastName"))
            .isEqualTo(orders.getFieldValueOfRow(2, "contactLastName"))
            .isNotEqualTo("Mustermann");
        assertThat(orders.getFieldValueOfRow(1, "contactLastName"))
            .isEqualTo(customers.getFieldValueOfRow(2, "contactLastName"));

        FileContent contacts = output("contacts.csv", semicolon);
        assertThat(column(contacts, "contactType")).containsExactly("TEL", "FAX", "EMAIL", "WEB");
        assertThat(contacts.getFieldValueOfRow(0, "value")).asString().startsWith("+41").isNotEqualTo("+43732123456789");
        assertThat(contacts.getFieldValueOfRow(1, "value")).asString().startsWith("+41");
        assertThat(contacts.getFieldValueOfRow(2, "value")).asString().contains("@").doesNotContain("mustermann");
        assertThat(contacts.getFieldValueOfRow(3, "value")).isEqualTo("https://www.example.org");

        assertThat(outputText("orders.csv")).startsWith("orderNo;customerId;contactLastName;customerTier;remark\n")
            .contains(";\"deliver; ring twice\"\n");
    }
}
