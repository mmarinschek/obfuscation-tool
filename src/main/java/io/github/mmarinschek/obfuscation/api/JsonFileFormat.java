package io.github.mmarinschek.obfuscation.api;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class JsonFileFormat implements FileFormat {

    private static final ObjectMapper objectMapper = new ObjectMapper()
        .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    @Override
    public FileContent read(Path file) {
        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> content = objectMapper.readValue(file.toFile(), List.class);
            return new FileContent(file.toString(), content);
        } catch (IOException e) {
            throw new UncheckedIOException("Error reading file: " + file, e);
        }
    }

    @Override
    public void write(FileContent fileContent, Path file) {
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), fileContent.getContent());
        } catch (IOException e) {
            throw new UncheckedIOException("Error writing file: " + file, e);
        }
    }
}
