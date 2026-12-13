package io.github.mmarinschek.obfuscation.api;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class ObfuscationConfig {

    private final String fileName;
    private final Map<String, List<FieldMapping>> fieldToMapping;
    private final List<FieldMapping> fieldMappings;
    private final List<ObfuscationPreprocessor> preprocessors = new ArrayList<>();
    private String idFieldName;
    private String countryFrom;

    @JsonCreator
    public ObfuscationConfig(@JsonProperty("fileName") String fileName,
                             @JsonProperty("mappings") List<FieldMapping> fieldMappings) {
        this.fileName = Objects.requireNonNull(fileName, "fileName");
        this.idFieldName = "id";
        this.fieldMappings = new ArrayList<>(Objects.requireNonNull(fieldMappings, "fieldMappings"));
        this.fieldToMapping = new HashMap<>();

        for (FieldMapping mapping : fieldMappings) {
            fieldToMapping.computeIfAbsent(mapping.getField(), k -> new ArrayList<>()).add(mapping);
        }
    }

    public ObfuscationConfig(String fileName) {
        this(fileName, Collections.emptyList());
    }

    public String getFileName() {
        return fileName;
    }

    public List<FieldMapping> getFieldMapping(String field) {
        return fieldToMapping.getOrDefault(field, List.of(FieldMapping.NONE_MAPPING));
    }

    @Override
    public String toString() {
        return "ObfuscationConfig{" +
                "fileName='" + fileName + '\'' +
                ", fieldToMapping=" + fieldToMapping +
                '}';
    }

    public ObfuscationConfig obfuscate(String fieldName, ObfuscationType obfuscationType) {
        return obfuscate(new FieldMapping(fieldName, obfuscationType));
    }

    public List<ObfuscationPreprocessor> getPreprocessors() {
        return Collections.unmodifiableList(preprocessors);
    }

    public String getIdFieldName() {
        return idFieldName;
    }

    public interface ObfuscationPreprocessor {
        void preprocess(Map<String, Object> data, ObfuscationContext obfuscationContext);
    }

    public ObfuscationConfig preprocess(ObfuscationPreprocessor obfuscationPreprocessor) {
        this.preprocessors.add(Objects.requireNonNull(obfuscationPreprocessor));
        return this;
    }

    public ObfuscationConfig obfuscate(FieldMapping fieldMapping) {
        this.fieldMappings.add(fieldMapping);
        this.fieldToMapping.computeIfAbsent(fieldMapping.getField(), k -> new ArrayList<>()).add(fieldMapping);
        return this;
    }

    @SuppressWarnings("unused")
    public ObfuscationConfig withIdFieldName(String idFieldName) {
        this.idFieldName = idFieldName;
        return this;
    }

    /**
     * The country of a row is derived from the original value of this field only, so rows with the same
     * value in this field get the same country in every file that uses the same setting.
     */
    public ObfuscationConfig countryFrom(String fieldName) {
        this.countryFrom = Objects.requireNonNull(fieldName, "fieldName");
        return this;
    }

    public Optional<String> getCountryFrom() {
        return Optional.ofNullable(countryFrom);
    }

    public List<FieldMapping> getFieldMappings() {
        return fieldMappings;
    }
}
