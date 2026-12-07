package at.irian.obfuscation.api;

import java.util.*;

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

    public FileContent obfuscate(ObfuscationConfig config, ObfuscationContext context, FileContent fileContent) {
        List<Map<String, Object>> dataList = fileContent.getContent();
        List<FieldMapping> fieldMappings = config.getFieldMappings();

        List<Map<String, Object>> newDataList = new ArrayList<>();
        for (Map<String, Object> data : dataList) {
            Map<String, Object> obfuscatedData = new HashMap<>();

            //make sure field mappings are applied in the sequence they are configured
            //sometimes some field mappings have to happen before others
            for (FieldMapping mapping : fieldMappings) {
                String fieldName = mapping.getField();
                Object fieldValue = data.get(mapping.getField());

                boolean shouldBeApplied = mapping.shouldBeApplied() && mapping.getApplyIf().call(data);

                if(shouldBeApplied) {
                    context.registerCurrentFieldMapping(mapping);
                    context.registerCurrentData(data);
                    Object obfuscatedValue = fieldValue==null?null:mapping.getObfuscationType().obfuscate(context, fieldValue);

                    if(mapping.isCheckUniqueness()) {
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

        return new FileContent(fileContent.getFileName(), newDataList);
    }
}
