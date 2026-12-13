package at.irian.obfuscation.api;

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
                    int length = ((String) value).length();
                    if (mapping.getContentGroup() != null) {
                        context.updateMaxLength(new MaxLengthKey.ByContentGroup(mapping.getContentGroup()), length);
                    } else {
                        context.updateMaxLength(new MaxLengthKey.ByFieldName(mapping.getField()), length);
                    }
                }
            }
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

    public FileContent obfuscate(ObfuscationConfig config, ObfuscationContext context, FileContent fileContent) {
        List<Map<String, Object>> dataList = fileContent.getContent();
        List<FieldMapping> fieldMappings = config.getFieldMappings();

        Set<FieldMapping> appliedMappings = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Map<String, Object>> newDataList = new ArrayList<>();
        for (Map<String, Object> data : dataList) {
            Map<String, Object> obfuscatedData = new HashMap<>();
            context.registerCurrentCountryKey(countryKeyOfRow(config, data));

            //make sure field mappings are applied in the sequence they are configured
            //sometimes some field mappings have to happen before others
            for (FieldMapping mapping : fieldMappings) {
                String fieldName = mapping.getField();
                Object fieldValue = data.get(mapping.getField());

                boolean shouldBeApplied = mapping.shouldBeApplied() && mapping.getApplyIf().call(data);

                if(shouldBeApplied) {
                    appliedMappings.add(mapping);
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
        }

        return new FileContent(fileContent.getFileName(), fileContent.getFieldNames(), newDataList);
    }
}
