package io.github.mmarinschek.obfuscation.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class CsvFileFormatTest {

    @TempDir
    Path directory;

    private Path fileWith(String content, Charset charset) throws IOException {
        Path file = directory.resolve("data.csv");
        Files.write(file, content.getBytes(charset));
        return file;
    }

    private FileContent read(String content) throws IOException {
        return read(content, new CsvSettings());
    }

    private FileContent read(String content, CsvSettings settings) throws IOException {
        return new CsvFileFormat(settings).read(fileWith(content, settings.getCharset()));
    }

    private String written(FileContent fileContent, CsvSettings settings) throws IOException {
        Path file = directory.resolve("written.csv");
        new CsvFileFormat(settings).write(fileContent, file);
        return new String(Files.readAllBytes(file), settings.getCharset());
    }

    private String readAndWritten(String content, CsvSettings settings) throws IOException {
        return written(read(content, settings), settings);
    }

    private static Map<String, Object> row(Object... keysAndValues) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            row.put(keysAndValues[i].toString(), keysAndValues[i + 1]);
        }
        return row;
    }

    @Test
    public void read_usesTheFirstRecordAsFieldNames_andKeepsTheColumnOrder() throws IOException {
        FileContent content = read("id,lastName,firstName\n1,Doe,John\n2,Smith,Jane\n");

        assertThat(content.getFieldNames()).containsExactly("id", "lastName", "firstName");
        assertThat(content.getContent()).hasSize(2);
        assertThat(new ArrayList<>(content.getContent().get(0).keySet())).containsExactly("id", "lastName", "firstName");
        assertThat(content.getContent().get(1)).isEqualTo(row("id", "2", "lastName", "Smith", "firstName", "Jane"));
    }

    @Test
    public void read_returnsEveryValueAsString() throws IOException {
        FileContent content = read("id,amount,zip\n1,12.50,04020\n");

        assertThat(content.getFieldValueOfRow(0, "id")).isEqualTo("1");
        assertThat(content.getFieldValueOfRow(0, "amount")).isEqualTo("12.50");
        assertThat(content.getFieldValueOfRow(0, "zip")).isEqualTo("04020");
    }

    @Test
    public void read_namesTheContentAfterTheFile() throws IOException {
        Path file = fileWith("id\n1\n", StandardCharsets.UTF_8);

        assertThat(new CsvFileFormat(new CsvSettings()).read(file).getFileName()).isEqualTo(file.toString());
    }

    @Test
    public void read_handlesQuotedValuesWithDelimiterQuoteAndLineBreak() throws IOException {
        FileContent content = read("id,text\n1,\"Doe, John\"\n2,\"He said \"\"hi\"\"\"\n3,\"line one\nline two\"\n");

        assertThat(content.getContent()).hasSize(3);
        assertThat(content.getFieldValueOfRow(0, "text")).isEqualTo("Doe, John");
        assertThat(content.getFieldValueOfRow(1, "text")).isEqualTo("He said \"hi\"");
        assertThat(content.getFieldValueOfRow(2, "text")).isEqualTo("line one\nline two");
    }

    @Test
    public void read_keepsSpacesAroundValues() throws IOException {
        FileContent content = read("id,name\n1, John \n");

        assertThat(content.getFieldValueOfRow(0, "name")).isEqualTo(" John ");
    }

    @Test
    public void read_returnsNullForEmptyCells_quotedOrNot() throws IOException {
        FileContent content = read("id,first,second,third\n1,,\"\",\n");

        assertThat(content.getContent().get(0)).containsOnlyKeys("id", "first", "second", "third");
        assertThat(content.getFieldValueOfRow(0, "first")).isNull();
        assertThat(content.getFieldValueOfRow(0, "second")).isNull();
        assertThat(content.getFieldValueOfRow(0, "third")).isNull();
    }

    @Test
    public void read_acceptsWindowsLineEndings() throws IOException {
        FileContent content = read("id,name\r\n1,John\r\n2,Jane\r\n");

        assertThat(content.getFieldNames()).containsExactly("id", "name");
        assertThat(content.getContent()).hasSize(2);
        assertThat(content.getFieldValueOfRow(1, "name")).isEqualTo("Jane");
    }

    @Test
    public void read_acceptsAFileWithoutLineEndingAtTheEnd() throws IOException {
        FileContent content = read("id,name\n1,John");

        assertThat(content.getContent()).hasSize(1);
        assertThat(content.getFieldValueOfRow(0, "name")).isEqualTo("John");
    }

    @Test
    public void read_skipsBlankLines_whenTheFileHasSeveralColumns() throws IOException {
        FileContent content = read("id,name\n1,John\n\n2,Jane\n\n");

        assertThat(content.getContent()).hasSize(2);
        assertThat(content.getFieldValueOfRow(1, "name")).isEqualTo("Jane");
    }

    @Test
    public void read_treatsABlankLineAsAnEmptyValue_whenTheFileHasOneColumn() throws IOException {
        FileContent content = read("name\nJohn\n\nJane\n");

        assertThat(content.getContent()).hasSize(3);
        assertThat(content.getFieldValueOfRow(0, "name")).isEqualTo("John");
        assertThat(content.getFieldValueOfRow(1, "name")).isNull();
        assertThat(content.getFieldValueOfRow(2, "name")).isEqualTo("Jane");
    }

    @Test
    public void read_ofAFileWithOnlyAHeader_returnsTheFieldNamesAndNoRows() throws IOException {
        FileContent content = read("id,name\n");

        assertThat(content.getFieldNames()).containsExactly("id", "name");
        assertThat(content.getContent()).isEmpty();
    }

    @Test
    public void read_usesTheConfiguredDelimiter() throws IOException {
        FileContent content = read("id;name;amount\n1;\"Doe; John\";1,5\n", new CsvSettings().withDelimiter(";"));

        assertThat(content.getFieldNames()).containsExactly("id", "name", "amount");
        assertThat(content.getFieldValueOfRow(0, "name")).isEqualTo("Doe; John");
        assertThat(content.getFieldValueOfRow(0, "amount")).isEqualTo("1,5");
    }

    @Test
    public void read_usesTheConfiguredTabDelimiter() throws IOException {
        FileContent content = read("id\tname\n1\tDoe, John\n", new CsvSettings().withDelimiter("\t"));

        assertThat(content.getFieldValueOfRow(0, "name")).isEqualTo("Doe, John");
    }

    @Test
    public void read_usesTheConfiguredCharset() throws IOException {
        FileContent content = read("id,name\n1,Müller Straße\n", new CsvSettings().withCharset(StandardCharsets.ISO_8859_1));

        assertThat(content.getFieldValueOfRow(0, "name")).isEqualTo("Müller Straße");
    }

    @Test
    public void read_removesTheByteOrderMark() throws IOException {
        FileContent content = read("﻿id,name\n1,John\n");

        assertThat(content.getFieldNames()).containsExactly("id", "name");
        assertThat(content.getFieldValueOfRow(0, "id")).isEqualTo("1");
    }

    @Test
    public void read_rejectsAnEmptyFile() {
        assertThatThrownBy(() -> read(""))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("data.csv")
            .hasMessageContaining("no header");
    }

    @Test
    public void read_rejectsDuplicateFieldNames() {
        assertThatThrownBy(() -> read("id,name,name\n1,John,Jane\n"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("data.csv")
            .hasMessageContaining("name");
    }

    @Test
    public void read_rejectsAnEmptyFieldName() {
        assertThatThrownBy(() -> read("id,,name\n1,John,Jane\n"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("data.csv");
    }

    @Test
    public void read_rejectsARecordWithTooFewValues_andNamesTheRecord() {
        assertThatThrownBy(() -> read("id,name,city\n1,John,Linz\n2,Jane\n"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("data.csv")
            .hasMessageContaining("record 2")
            .hasMessageContaining("has 2 values")
            .hasMessageContaining("3 columns");
    }

    @Test
    public void read_rejectsARecordWithTooManyValues() {
        assertThatThrownBy(() -> read("id,name\n1,Doe, John\n"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("record 1")
            .hasMessageContaining("has 3 values");
    }

    @Test
    public void read_rejectsAQuoteThatIsNotClosed() {
        assertThatThrownBy(() -> read("id,name\n1,\"John\n2,Jane\n"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("data.csv");
    }

    @Test
    public void read_rejectsAMissingFile() {
        Path missing = directory.resolve("missing.csv");

        assertThatThrownBy(() -> new CsvFileFormat(new CsvSettings()).read(missing))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("missing.csv");
    }

    @Test
    public void write_writesTheHeaderAndTheRowsInTheOrderOfTheFieldNames() throws IOException {
        FileContent content = new FileContent("data.csv", List.of("id", "name"),
            List.of(row("name", "John", "id", "1"), row("id", "2", "name", "Jane")));

        assertThat(written(content, new CsvSettings())).isEqualTo("id,name\n1,John\n2,Jane\n");
    }

    @Test
    public void write_withoutFieldNames_usesTheFieldsOfTheFirstRow() throws IOException {
        FileContent content = new FileContent("data.csv", List.of(row("id", 1, "name", "John"), row("id", 2, "name", "Jane")));

        assertThat(written(content, new CsvSettings())).isEqualTo("id,name\n1,John\n2,Jane\n");
    }

    @Test
    public void write_withoutFieldNamesAndWithoutRows_isRejected() {
        FileContent content = new FileContent("data.csv", List.of());

        assertThatThrownBy(() -> written(content, new CsvSettings()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("data.csv");
    }

    @Test
    public void write_ofContentWithoutRows_writesTheHeader() throws IOException {
        FileContent content = new FileContent("data.csv", List.of("id", "name"), List.of());

        assertThat(written(content, new CsvSettings())).isEqualTo("id,name\n");
    }

    @Test
    public void write_quotesOnlyValuesThatNeedIt() throws IOException {
        FileContent content = new FileContent("data.csv", List.of("id", "text"), List.of(
            row("id", "1", "text", "plain"),
            row("id", "2", "text", "Doe, John"),
            row("id", "3", "text", "He said \"hi\""),
            row("id", "4", "text", "line one\nline two")));

        assertThat(written(content, new CsvSettings())).isEqualTo(
            "id,text\n1,plain\n2,\"Doe, John\"\n3,\"He said \"\"hi\"\"\"\n4,\"line one\nline two\"\n");
    }

    @Test
    public void write_writesNullAndEmptyStringAsEmptyCell_inEveryColumn() throws IOException {
        FileContent content = new FileContent("data.csv", List.of("first", "second", "third"), List.of(
            row("first", null, "second", "", "third", null),
            row("first", "", "second", null, "third", "x")));

        assertThat(written(content, new CsvSettings())).isEqualTo("first,second,third\n,,\n,,x\n");
    }

    @Test
    public void write_writesAMissingFieldAsEmptyCell() throws IOException {
        FileContent content = new FileContent("data.csv", List.of("id", "name"), List.of(row("id", "1")));

        assertThat(written(content, new CsvSettings())).isEqualTo("id,name\n1,\n");
    }

    @Test
    public void write_writesNumbersAsText() throws IOException {
        FileContent content = new FileContent("data.csv", List.of("int", "long", "double"),
            List.of(row("int", 42, "long", 4200000000L, "double", 1.5)));

        assertThat(written(content, new CsvSettings())).isEqualTo("int,long,double\n42,4200000000,1.5\n");
    }

    @Test
    public void write_withQuoteAllValues_quotesEveryValueExceptEmptyCells() throws IOException {
        FileContent content = new FileContent("data.csv", List.of("id", "name", "city"),
            List.of(row("id", "1", "name", null, "city", "Linz")));

        assertThat(written(content, new CsvSettings().withQuoteAllValues(true)))
            .isEqualTo("\"id\",\"name\",\"city\"\n\"1\",,\"Linz\"\n");
    }

    @Test
    public void write_usesTheConfiguredDelimiterLineSeparatorAndCharset() throws IOException {
        CsvSettings settings = new CsvSettings().withDelimiter(";").withLineSeparator("\r\n")
            .withCharset(StandardCharsets.ISO_8859_1);
        FileContent content = new FileContent("data.csv", List.of("id", "name"),
            List.of(row("id", "1", "name", "Müller; Straße")));
        Path file = directory.resolve("written.csv");

        new CsvFileFormat(settings).write(content, file);

        assertThat(Files.readAllBytes(file))
            .isEqualTo("id;name\r\n1;\"Müller; Straße\"\r\n".getBytes(StandardCharsets.ISO_8859_1));
    }

    @Test
    public void write_writesAByteOrderMarkOnlyWhenConfigured() throws IOException {
        FileContent content = new FileContent("data.csv", List.of("id"), List.of(row("id", "1")));

        assertThat(written(content, new CsvSettings())).isEqualTo("id\n1\n");
        assertThat(written(content, new CsvSettings().withByteOrderMark(true))).isEqualTo("﻿id\n1\n");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "id,name,city\n1,John,Linz\n2,Jane,Wien\n",
        "id,name,city\n1,,\n,,Wien\n,,\n",
        "id,text\n1,\"Doe, John\"\n2,\"He said \"\"hi\"\"\"\n3,\"line one\nline two\"\n",
        "id,text\n1,\" leading\"\n2,\"trailing \"\n",
        "id,text\n1,Müller Straße Łódź Żabbar\n",
        "id,text\n1,'single quotes'\n2,semi;colon\n3,back\\slash\n",
        "name\nJohn\n\nJane\n",
        "\"a,b\",\"c\"\"d\"\n1,2\n",
        "id,name\n"
    })
    public void aFileInNormalForm_isWrittenExactlyAsItWasRead(String content) throws IOException {
        assertThat(readAndWritten(content, new CsvSettings())).isEqualTo(content);
    }

    @ParameterizedTest
    @ValueSource(strings = {"plain", "with,comma", "with;semicolon", "with\"quote", "\"", "\"\"", "with\nnewline",
        "with\r\ncarriage return", " leading space", "trailing space ", "\ttab", "#hash", "'apostrophe'", "back\\slash",
        "ümläuts ß Łódź", "日本語", "😀 emoji", "=SUM(A1)", "a,b;c\"d\ne", ",", ";", " "})
    public void everyValue_isReadBackAsItWasWritten(String value) throws IOException {
        for (String delimiter : List.of(",", ";", "\t", "|")) {
            for (boolean quoteAll : List.of(false, true)) {
                for (String lineSeparator : List.of("\n", "\r\n")) {
                    CsvSettings settings = new CsvSettings().withDelimiter(delimiter).withQuoteAllValues(quoteAll)
                        .withLineSeparator(lineSeparator);
                    FileContent original = new FileContent("data.csv", List.of("first", "middle", "last"), List.of(
                        row("first", value, "middle", "x", "last", value),
                        row("first", "y", "middle", value, "last", "z")));

                    FileContent readBack = read(written(original, settings), settings);

                    assertThat(readBack.getFieldNames()).containsExactly("first", "middle", "last");
                    assertThat(readBack.getContent()).isEqualTo(original.getContent());
                }
            }
        }
    }

    @Test
    public void fieldNamesWithSpecialCharacters_areReadBackAsTheyWereWritten() throws IOException {
        List<String> fieldNames = Arrays.asList("with,comma", "with \"quote\"", "with space", "ümlaut");
        FileContent original = new FileContent("data.csv", fieldNames,
            List.of(row("with,comma", "1", "with \"quote\"", "2", "with space", "3", "ümlaut", "4")));

        FileContent readBack = read(written(original, new CsvSettings()));

        assertThat(readBack.getFieldNames()).isEqualTo(fieldNames);
        assertThat(readBack.getContent()).isEqualTo(original.getContent());
    }

    @Test
    public void settings_rejectADelimiterWithMoreThanOneCharacter() {
        assertThatThrownBy(() -> new CsvSettings().withDelimiter("||")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CsvSettings().withDelimiter("")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    public void settings_rejectAnUnknownLineSeparator() {
        assertThatThrownBy(() -> new CsvSettings().withLineSeparator(";")).isInstanceOf(IllegalArgumentException.class);
    }
}
