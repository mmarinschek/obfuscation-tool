package io.github.mmarinschek.obfuscation.api;

import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@SuppressWarnings("UnusedReturnValue")
public class ObfuscationContext {
    private final String hashSeed;
    private final ObfuscationMappedValueRegister mappedValueRegister;

    private FieldMapping currentFieldMapping;
    private Map<String, Object> currentData;
    private String currentCountryKey;

    private final boolean assertTypeFits;
    private final String currentIdFieldName;

    public FieldMapping getCurrentFieldMapping() {
        return currentFieldMapping;
    }

    public boolean isAssertTypeFits() {
        return assertTypeFits;
    }

    public ObfuscationContext register(String nameOfRegister, Object key, Object value) {
        mappedValueRegister.register(nameOfRegister, Objects.requireNonNull(key, "key"), value);
        return this;
    }

    public ObfuscationContext registerIfIdValuePresent(String nameOfRegister, Object value) {

        Optional<Object> idValueOpt = findCurrentIdValue();

        if(idValueOpt.isEmpty()) {
            //do not register if we don't have an id
            return this;
        }

        mappedValueRegister.register(nameOfRegister, idValueOpt.get(), value);
        return this;
    }

    private Optional<Object> findCurrentIdValue() {
        return Optional.ofNullable(currentData.get(currentIdFieldName));
    }

    private Optional<Object> findRegisteredValue(String nameOfRegister, Object currentIdValue) {
        if(!mappedValueRegister.isRegistered(nameOfRegister, currentIdValue)) {
            return Optional.empty();
        }
        return Optional.of(mappedValueRegister.getRegisteredValue(nameOfRegister, currentIdValue));
    }

    public Object getRegisteredValue(String nameOfRegister, Object key) {
        return mappedValueRegister.getRegisteredValue(nameOfRegister, Objects.requireNonNull(key, "key"));
    }

    public boolean isRegistered(String nameOfRegister, Object key) {
        return mappedValueRegister.isRegistered(nameOfRegister, Objects.requireNonNull(key, "key"));
    }

    public Map<String, Object> getCurrentData() {
        return currentData;
    }

    public Object getCurrentIdValue() {
        Object currentIdValue = currentData.get(currentIdFieldName);
        return Objects.requireNonNull(currentIdValue, "No id value found for : "+currentIdFieldName);
    }

    private static class OriginalAndObfuscatedValue {
        private final Object obfuscatedValue;
        private final Object originalValue;

        public OriginalAndObfuscatedValue(Object obfuscatedValue, Object originalValue) {
            this.obfuscatedValue = obfuscatedValue;
            this.originalValue = originalValue;
        }

        @Override
        public boolean equals(Object o) {
            if (o == null || getClass() != o.getClass()) return false;

            OriginalAndObfuscatedValue that = (OriginalAndObfuscatedValue) o;
            return Objects.equals(obfuscatedValue, that.obfuscatedValue) && Objects.equals(originalValue, that.originalValue);
        }

        @Override
        public int hashCode() {
            int result = Objects.hashCode(obfuscatedValue);
            result = 31 * result + Objects.hashCode(originalValue);
            return result;
        }

        @Override
        public String toString() {
            return "OriginalAndObfuscatedValue{" +
                "obfuscatedValue=" + obfuscatedValue +
                ", originalValue=" + originalValue +
                '}';
        }
    }

    private static class FieldNameAndValue {
        private final String fieldName;
        private final Object obfuscatedValue;
        public FieldNameAndValue(String fieldName, Object obfuscatedValue) {
            this.fieldName = Objects.requireNonNull(fieldName, "fieldName");
            this.obfuscatedValue = obfuscatedValue;
        }

        @Override
        public boolean equals(Object o) {
            if (o == null || getClass() != o.getClass()) return false;
            FieldNameAndValue that = (FieldNameAndValue) o;
            return Objects.equals(fieldName, that.fieldName) && Objects.equals(obfuscatedValue, that.obfuscatedValue);
        }

        @Override
        public int hashCode() {
            return Objects.hash(fieldName, obfuscatedValue);
        }

        @Override
        public String toString() {
            return "FieldNameAndValue{" +
                "fieldName='" + fieldName + '\'' +
                ", obfuscatedValue=" + obfuscatedValue +
                '}';
        }
    }

    private final Map<FieldNameAndValue, OriginalAndObfuscatedValue> alreadyRegisteredObjectsForUniquenessChecks = new HashMap<>();
    private final Set<FieldMapping> fieldMappingsWithMatch = Collections.newSetFromMap(new IdentityHashMap<>());
    private final SharedObfuscationState sharedState;
    private final List<Country> defaultCountries;

    public ObfuscationContext(ObfuscationMappedValueRegister mappedValueRegister,
                              String hashSeed, boolean assertTypeFits, String currentIdFieldName) {
        this(mappedValueRegister, hashSeed, assertTypeFits, currentIdFieldName, new SharedObfuscationState(), Country.ALL);
    }

    public ObfuscationContext(ObfuscationMappedValueRegister mappedValueRegister,
                              String hashSeed, boolean assertTypeFits, String currentIdFieldName,
                              SharedObfuscationState sharedState, List<Country> defaultCountries) {
        if (defaultCountries.isEmpty()) {
            throw new IllegalArgumentException("at least one country is required");
        }
        this.defaultCountries = List.copyOf(defaultCountries);
        this.mappedValueRegister = Objects.requireNonNull(mappedValueRegister, "mappedValueRegister");
        this.hashSeed = Objects.requireNonNull(hashSeed, "hashSeed");
        this.assertTypeFits = assertTypeFits;
        this.currentIdFieldName = Objects.requireNonNull(currentIdFieldName, "currentIdFieldName");
        this.sharedState = Objects.requireNonNull(sharedState, "sharedState");
    }

    public static ObfuscationContext empty() {
        return new ObfuscationContext(new ObfuscationMappedValueRegister(), "test", true, "id")
            .registerCurrentFieldMapping(FieldMapping.NONE_MAPPING)
            .registerCurrentData(Map.of("id", 1));
    }

    public ObfuscationContext registerCurrentFieldMapping(FieldMapping fieldMapping) {
        this.currentFieldMapping = fieldMapping;
        return this;
    }

    public ObfuscationContext registerCurrentData(Map<String, Object> data) {
        this.currentData = data;
        return this;
    }

    @SuppressWarnings("unused")
    public Object getCurrentRegisteredValue(String nameOfRegister) {
        return getRegisteredValue(nameOfRegister, getCurrentIdValue());
    }

    public Optional<Object> findCurrentRegisteredValue(String nameOfRegister) {
        Optional<Object> currentIdValue = findCurrentIdValue();
        if (currentIdValue.isPresent()) {
            return findRegisteredValue(nameOfRegister, currentIdValue.get());
        }
        return Optional.empty();
    }

    public void assertIsUnique(String fieldName, Object obfuscatedValue, Object originalValue) {

        FieldNameAndValue key = new FieldNameAndValue(fieldName, obfuscatedValue);

        OriginalAndObfuscatedValue registeredValue = alreadyRegisteredObjectsForUniquenessChecks.get(key);

        if(registeredValue != null) {
            throw new IllegalStateException("Field : "+key.fieldName +" obfuscated value : "+key.obfuscatedValue+
                " already generated by obfuscation - already registered original value : "+
                    registeredValue.originalValue+" current original value : "+originalValue);
        }

        alreadyRegisteredObjectsForUniquenessChecks.put(key, new OriginalAndObfuscatedValue(obfuscatedValue, originalValue));
    }

    public void updateMaxLength(MaxLengthKey.ByFieldName key, int length) {
        sharedState.updateMaxLength(key, length);
    }

    public void updateMaxLength(MaxLengthKey.ByContentGroup key, int length) {
        sharedState.updateMaxLength(key, length);
    }

    public ObfuscationContext withMaxLength(MaxLengthKey.ByContentGroup key, int maxLength) {
        sharedState.updateMaxLength(key, maxLength);
        return this;
    }

    public int maxLengthForCurrentField() {
        MaxLengthKey key = MaxLengthKey.forMapping(getCurrentFieldMapping());
        return sharedState.getMaxLength(key);
    }

    public List<Country> countriesForCurrentField() {
        List<Country> countriesOfField = getCurrentFieldMapping().getCountries();
        return countriesOfField.isEmpty() ? defaultCountries : countriesOfField;
    }

    public void registerMatchOfCurrentFieldMapping() {
        fieldMappingsWithMatch.add(currentFieldMapping);
    }

    public boolean hasMatch(FieldMapping fieldMapping) {
        return fieldMappingsWithMatch.contains(fieldMapping);
    }

    public ObfuscationContext registerCurrentCountryKey(String countryKey) {
        this.currentCountryKey = countryKey;
        return this;
    }

    /**
     * The value that decides the country of all country specific fields of the current row.
     * Empty when a strategy is used without a row.
     */
    public Optional<String> findCountryKey() {
        return Optional.ofNullable(currentCountryKey);
    }

    public String getHashSeed() {
        return hashSeed;
    }
}
