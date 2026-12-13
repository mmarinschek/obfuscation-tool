package io.github.mmarinschek.obfuscation.api;

import java.util.*;
import java.util.stream.Collectors;

public class FileContentObfuscator {

    public void calculateMaxLengths(ObfuscationConfig config, ObfuscationContext context, FileContent fileContent) {
        List<Map<String, Object>> dataList = fileContent.getContent();
        List<FieldMapping> fieldMappings = config.getFieldMappings();

        for (Map<String, Object> row : dataList) {
            for (FieldMapping mapping : fieldMappings) {
                Object value = row.get(mapping.getField());
                if (!(value instanceof String)) continue;

                boolean shouldCount = !mapping.hasExplicitFilter() || mapping.getApplyIf().call(row);
                if (shouldCount) {
                    updateMaxLength(context, mapping, ((String) value).length());
                    ObfuscationStrategies.forEachTypedGroup(mapping, (String) value,
                        (groupMapping, groupText) -> updateMaxLength(context, groupMapping, groupText.length()));
                }
            }
        }
    }

    private static void updateMaxLength(ObfuscationContext context, FieldMapping mapping, int length) {
        if (mapping.getContentGroup() != null) {
            context.updateMaxLength(new MaxLengthKey.ByContentGroup(mapping.getContentGroup()), length);
        } else {
            context.updateMaxLength(new MaxLengthKey.ByFieldName(mapping.getField()), length);
        }
    }

    /**
     * All country specific fields of a row get the same country. The country is derived from the field
     * configured with countryFrom, or from the original values of all country specific fields together.
     */
    private static String countryKeyOfRow(ObfuscationConfig config, Map<String, Object> row) {
        Optional<Object> valueOfCountryField = config.getCountryFrom().map(row::get);
        if (valueOfCountryField.isPresent()) {
            return valueOfCountryField.get().toString();
        }
        return config.getFieldMappings().stream()
            .filter(mapping -> mapping.getObfuscationType().isCountrySpecific())
            .filter(mapping -> mapping.shouldBeApplied() && mapping.getApplyIf().call(row))
            .map(mapping -> String.valueOf(row.get(mapping.getField())))
            .collect(Collectors.joining("\u001F"));
    }

    /**
     * A condition that matches no row leaves the original values of its field in the output. The usual cause
     * is a mistake in the condition, for example a comparison with a number in a CSV file, where every value
     * is text.
     */
    private static void assertEveryConditionMatchedARow(List<FieldMapping> fieldMappings, Set<FieldMapping> appliedMappings,
                                                        String fileName) {
        for (FieldMapping mapping : fieldMappings) {
            if (mapping.hasExplicitFilter() && !mapping.isMayMatchNoRow() && !appliedMappings.contains(mapping)) {
                throw new IllegalStateException("The condition of " + mapping + " matched no row of file " + fileName
                    + ", so no value of this field was replaced by it. Correct the condition (every value of a CSV file"
                    + " is text), or call mayMatchNoRow() on the field mapping if the file can have no such row.");
            }
        }
    }

    /**
     * A value without a match of the expression stays as it is. An expression that matches no value of the
     * whole file replaced nothing, which is usually a mistake in the expression.
     */
    private static void assertEveryExpressionMatchedAValue(List<FieldMapping> fieldMappings, ObfuscationContext context,
                                                           String fileName) {
        for (FieldMapping mapping : fieldMappings) {
            if (mapping.getObfuscationType() == ObfuscationType.REGEX_REPLACE && !mapping.isMayMatchNoRow()
                && !context.hasMatch(mapping)) {
                throw new IllegalStateException("The expression of " + mapping + " matched no value of file " + fileName
                    + ", so nothing of this field was replaced. Correct the expression, or call mayMatchNoRow() on the"
                    + " field mapping if the file can be without a match.");
            }
        }
    }

    /**
     * A field with conditions must have a matching mapping for every row that has a value. Otherwise a row
     * that nobody thought of would keep its original value. Rows that are to keep their value need a mapping
     * of type NONE. The message does not contain the value.
     */
    private static Optional<String> fieldWithoutMatchingCondition(List<FieldMapping> fieldMappings,
                                                                  Set<String> fieldsWithAppliedMapping, Map<String, Object> row) {
        return fieldMappings.stream()
            .filter(FieldMapping::hasExplicitFilter)
            .map(FieldMapping::getField)
            .filter(field -> row.get(field) != null && !fieldsWithAppliedMapping.contains(field))
            .findFirst();
    }

    public FileContent obfuscate(ObfuscationConfig config, ObfuscationContext context, FileContent fileContent) {
        List<Map<String, Object>> dataList = fileContent.getContent();
        List<FieldMapping> fieldMappings = config.getFieldMappings();

        Set<FieldMapping> appliedMappings = Collections.newSetFromMap(new IdentityHashMap<>());
        String firstRowWithoutMatchingCondition = null;
        List<Map<String, Object>> newDataList = new ArrayList<>();
        for (Map<String, Object> data : dataList) {
            Map<String, Object> obfuscatedData = new HashMap<>();
            Set<String> fieldsWithAppliedMapping = new HashSet<>();
            context.registerCurrentCountryKey(countryKeyOfRow(config, data));

            //make sure field mappings are applied in the sequence they are configured
            //sometimes some field mappings have to happen before others
            for (FieldMapping mapping : fieldMappings) {
                String fieldName = mapping.getField();
                Object fieldValue = data.get(mapping.getField());

                boolean shouldBeApplied = mapping.shouldBeApplied() && mapping.getApplyIf().call(data);

                if(shouldBeApplied) {
                    appliedMappings.add(mapping);
                    fieldsWithAppliedMapping.add(fieldName);
                    context.registerCurrentFieldMapping(mapping);
                    context.registerCurrentData(data);
                    Object obfuscatedValue = fieldValue==null?null:mapping.getObfuscationType().obfuscate(context, fieldValue);

                    if(mapping.isCheckUniqueness() && obfuscatedValue != null) {
                        context.assertIsUnique(mapping.getField(), obfuscatedValue, fieldValue);
                    }

                    obfuscatedData.put(fieldName, obfuscatedValue);
                }
                else {
                    if(!obfuscatedData.containsKey(fieldName)) {
                        obfuscatedData.put(fieldName, fieldValue);
                    }
                }
            }

            if (firstRowWithoutMatchingCondition == null) {
                int rowNumber = newDataList.size() + 1;
                firstRowWithoutMatchingCondition = fieldWithoutMatchingCondition(fieldMappings, fieldsWithAppliedMapping, data)
                    .map(field -> "No condition of field " + field + " matched row " + rowNumber + " of file "
                        + fileContent.getFileName() + ", so the original value would stay in the output. Add a field"
                        + " mapping for these rows, of type NONE if they are to keep their value.")
                    .orElse(null);
            }

            //now make sure we write the result file in the sequence of the input file
            Map<String, Object> newData = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                String fieldName = entry.getKey();

                Object obfuscatedValue = entry.getValue();
                if(obfuscatedData.containsKey(fieldName)) {
                    obfuscatedValue = obfuscatedData.get(fieldName);
                }
                newData.put(fieldName, obfuscatedValue);
            }
            newDataList.add(newData);
        }

        if (!dataList.isEmpty()) {
            assertEveryConditionMatchedARow(fieldMappings, appliedMappings, fileContent.getFileName());
            assertEveryExpressionMatchedAValue(fieldMappings, context, fileContent.getFileName());
        }
        if (firstRowWithoutMatchingCondition != null) {
            throw new IllegalStateException(firstRowWithoutMatchingCondition);
        }

        return new FileContent(fileContent.getFileName(), fileContent.getFieldNames(), newDataList);
    }
}
