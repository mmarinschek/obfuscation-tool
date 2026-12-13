package io.github.mmarinschek.obfuscation.api;

import java.util.*;

public class FileContent {

    private final String fileName;
    private final List<String> fieldNames;
    private final List<Map<String, Object>> content;

    public FileContent(String fileName, List<Map<String, Object>> content) {
        this(fileName, List.of(), content);
    }

    /**
     * @param fieldNames the columns of a file with a header (CSV), in their order. Empty for a file without a header (JSON).
     */
    public FileContent(String fileName, List<String> fieldNames, List<Map<String, Object>> content) {
        this.fileName = Objects.requireNonNull(fileName, "fileName must not be null");
        this.fieldNames = List.copyOf(Objects.requireNonNull(fieldNames, "fieldNames must not be null"));
        this.content = Objects.requireNonNull(content, "content must not be null");
    }

    public FileContent named(String newFileName) {
        return new FileContent(newFileName, fieldNames, content);
    }

    public String getFileName() {
        return fileName;
    }

    public List<String> getFieldNames() {
        return fieldNames;
    }

    public List<Map<String, Object>> getContent() {
        return content;
    }

    public Object getFieldValueOfRow(int rowIndex, String fieldName) {
        return content.get(rowIndex).get(fieldName);
    }
}
