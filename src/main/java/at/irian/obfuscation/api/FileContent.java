package at.irian.obfuscation.api;

import java.util.*;

public class FileContent {

    private final String fileName;
    private final List<Map<String, Object>> content;

    public FileContent(String fileName, List<Map<String, Object>> content) {
        this.fileName = Objects.requireNonNull(fileName, "fileName must not be null");
        this.content = Objects.requireNonNull(content, "content must not be null");
    }

    public String getFileName() {
        return fileName;
    }

    public List<Map<String, Object>> getContent() {
        return content;
    }

    public Object getFieldValueOfRow(int rowIndex, String fieldName) {
        return content.get(rowIndex).get(fieldName);
    }
}
