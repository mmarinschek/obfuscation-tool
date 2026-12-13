package io.github.mmarinschek.obfuscation.api;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import groovy.lang.Closure;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class FieldMapping {

    private final String field;
    private final ObfuscationType obfuscationType;
    private final Map<ObfuParam, Object> params;
    private Closure<Boolean> applyIf;
    private boolean checkUniqueness;
    private boolean mayMatchNoRow;
    private String contentGroup;
    private List<Country> countries = List.of();

    @JsonCreator
    public FieldMapping(@JsonProperty("field") String field,
                        @JsonProperty("obfuscationType") ObfuscationType obfuscationType) {
        this.field = Objects.requireNonNull(field, "field");
        this.obfuscationType = Objects.requireNonNull(obfuscationType, "obfuscationType");
        this.checkUniqueness = obfuscationType.isValueUniqueByDefault();
        this.params = new HashMap<>();
    }

    public FieldMapping setApplyIf(Closure<Boolean> applyIf) {
        this.applyIf = applyIf;
        return this;
    }

    @SuppressWarnings("unused")
    public FieldMapping checkUniqueness(boolean unique) {
        this.checkUniqueness = unique;
        return this;
    }

    public Closure<Boolean> getApplyIf() {
        return applyIf != null ? applyIf : new Closure<>(this) {
            @Override
            public Boolean call(Object ... args) {
                return true;
            }
        };
    }

    public boolean hasExplicitFilter() {
        return applyIf != null;
    }

    public FieldMapping mayMatchNoRow() {
        this.mayMatchNoRow = true;
        return this;
    }

    public boolean isMayMatchNoRow() {
        return mayMatchNoRow;
    }

    public FieldMapping contentGroup(String contentGroup) {
        this.contentGroup = Objects.requireNonNull(contentGroup, "contentGroup");
        return this;
    }

    public FieldMapping withCountries(Country... countries) {
        this.countries = Country.listOf(countries);
        return this;
    }

    public List<Country> getCountries() {
        return countries;
    }

    public String getContentGroup() {
        return contentGroup;
    }

    public String getField() {
        return field;
    }

    public ObfuscationType getObfuscationType() {
        return obfuscationType;
    }

    public Object getParam(ObfuParam key) {
        return Objects.requireNonNull(params.get(key), "param " + key + " is null");
    }

    @Override
    public String toString() {
        return "FieldMapping{" +
                "field='" + field + '\'' +
                ", obfuscationType=" + obfuscationType +
                '}';
    }

    public FieldMapping withParam(ObfuParam key, Object value) {
        this.params.put(key, value);
        return this;
    }

    public boolean shouldBeApplied() {
        return !getField().equals(NONE_MAPPING.getField());
    }

    public static final FieldMapping NONE_MAPPING = new FieldMapping("$$$NOT_DEFINED$$$", ObfuscationType.NONE);

    public boolean isCheckUniqueness() {
        return checkUniqueness;
    }
}
