package io.github.mmarinschek.obfuscation.api;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class CsvSettings {

    private char delimiter = ',';
    private Charset charset = StandardCharsets.UTF_8;
    private String lineSeparator = "\n";
    private boolean quoteAllValues = false;
    private boolean byteOrderMark = false;

    public CsvSettings withDelimiter(String delimiter) {
        if (Objects.requireNonNull(delimiter, "delimiter").length() != 1) {
            throw new IllegalArgumentException("the delimiter must be one character, but is: '" + delimiter + "'");
        }
        this.delimiter = delimiter.charAt(0);
        return this;
    }

    public CsvSettings withCharset(Charset charset) {
        this.charset = Objects.requireNonNull(charset, "charset");
        return this;
    }

    public CsvSettings withLineSeparator(String lineSeparator) {
        if (!"\n".equals(lineSeparator) && !"\r\n".equals(lineSeparator)) {
            throw new IllegalArgumentException("the line separator must be \\n or \\r\\n");
        }
        this.lineSeparator = lineSeparator;
        return this;
    }

    public CsvSettings withQuoteAllValues(boolean quoteAllValues) {
        this.quoteAllValues = quoteAllValues;
        return this;
    }

    public CsvSettings withByteOrderMark(boolean byteOrderMark) {
        this.byteOrderMark = byteOrderMark;
        return this;
    }

    public char getDelimiter() {
        return delimiter;
    }

    public Charset getCharset() {
        return charset;
    }

    public String getLineSeparator() {
        return lineSeparator;
    }

    public boolean isQuoteAllValues() {
        return quoteAllValues;
    }

    public boolean isByteOrderMark() {
        return byteOrderMark;
    }
}
