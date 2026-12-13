package io.github.mmarinschek.obfuscation.api;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.DuplicateHeaderMode;
import org.apache.commons.csv.QuoteMode;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The first record of a CSV file is the header. Every value is a String. An empty cell is read as null
 * and null is written as an empty cell, so empty cells are not obfuscated.
 */
public class CsvFileFormat implements FileFormat {

    private static final char BYTE_ORDER_MARK = '﻿';

    private final CsvSettings settings;

    public CsvFileFormat(CsvSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public FileContent read(Path file) {
        try (BufferedReader reader = Files.newBufferedReader(file, settings.getCharset())) {
            skipByteOrderMark(reader);
            try (CSVParser parser = readFormat().parse(reader)) {
                List<String> fieldNames = parser.getHeaderNames();
                if (fieldNames.isEmpty()) {
                    throw new IllegalArgumentException("the file has no header");
                }
                return new FileContent(file.toString(), fieldNames, readRows(parser, fieldNames));
            }
        } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Error reading file: " + file + ": " + reasonOf(e), e);
        }
    }

    private String reasonOf(Exception e) {
        if (e instanceof CharacterCodingException || e.getCause() instanceof CharacterCodingException) {
            return "the file is not encoded in " + settings.getCharset().name()
                + ", set the charset of the file with CsvSettings.withCharset";
        }
        return e.getMessage();
    }

    private static List<Map<String, Object>> readRows(CSVParser parser, List<String> fieldNames) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CSVRecord record : parser) {
            if (isBlankLine(record) && fieldNames.size() > 1) {
                continue;
            }
            if (record.size() != fieldNames.size()) {
                throw new IllegalArgumentException("record " + record.getRecordNumber() + " (ends in line "
                    + parser.getCurrentLineNumber() + ") has " + record.size() + " values, but the header has "
                    + fieldNames.size() + " columns");
            }
            Map<String, Object> row = new LinkedHashMap<>();
            for (int column = 0; column < fieldNames.size(); column++) {
                row.put(fieldNames.get(column), record.get(column));
            }
            rows.add(row);
        }
        return rows;
    }

    private static boolean isBlankLine(CSVRecord record) {
        return record.size() == 1 && record.get(0) == null;
    }

    private static void skipByteOrderMark(BufferedReader reader) throws IOException {
        reader.mark(1);
        if (reader.read() != BYTE_ORDER_MARK) {
            reader.reset();
        }
    }

    @Override
    public void write(FileContent fileContent, Path file) {
        List<String> fieldNames = fieldNamesOf(fileContent);
        try (BufferedWriter writer = Files.newBufferedWriter(file, settings.getCharset())) {
            if (settings.isByteOrderMark()) {
                writer.write(BYTE_ORDER_MARK);
            }
            CSVPrinter printer = new CSVPrinter(writer, writeFormat());
            printer.printRecord(fieldNames);
            for (Map<String, Object> row : fileContent.getContent()) {
                for (String fieldName : fieldNames) {
                    printer.print(emptyToNull(row.get(fieldName)));
                }
                printer.println();
            }
            printer.flush();
        } catch (IOException e) {
            throw new UncheckedIOException("Error writing file: " + file, e);
        }
    }

    private static Object emptyToNull(Object value) {
        return "".equals(value) ? null : value;
    }

    private static List<String> fieldNamesOf(FileContent fileContent) {
        if (!fileContent.getFieldNames().isEmpty()) {
            return fileContent.getFieldNames();
        }
        if (fileContent.getContent().isEmpty()) {
            throw new IllegalArgumentException("a CSV file needs field names or at least one row: " + fileContent.getFileName());
        }
        return new ArrayList<>(fileContent.getContent().get(0).keySet());
    }

    private CSVFormat readFormat() {
        return CSVFormat.DEFAULT.builder()
            .setDelimiter(settings.getDelimiter())
            .setHeader()
            .setSkipHeaderRecord(true)
            .setNullString("")
            .setIgnoreEmptyLines(false)
            .setAllowMissingColumnNames(false)
            .setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW)
            .get();
    }

    private CSVFormat writeFormat() {
        return CSVFormat.DEFAULT.builder()
            .setDelimiter(settings.getDelimiter())
            .setRecordSeparator(settings.getLineSeparator())
            .setNullString("")
            .setQuoteMode(settings.isQuoteAllValues() ? QuoteMode.ALL_NON_NULL : QuoteMode.MINIMAL)
            .get();
    }
}
