package io.github.mmarinschek.obfuscation.api;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import groovy.lang.Closure;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;

public class FieldMapping {

    private final String field;
    private final ObfuscationType obfuscationType;
    private final Map<ObfuParam, Object> params;
    private Closure<Boolean> applyIf;
    private boolean checkUniqueness;
    private boolean mayMatchNoRow;
    private String contentGroup;
    private List<Country> countries = List.of();
    private List<BigDecimal> bounds = List.of();
    private String pattern;
    private Pattern regex;
    private final Map<Integer, FieldMapping> groupMappings = new HashMap<>();

    static final char DIGIT_PLACEHOLDER = '#';
    static final char LETTER_PLACEHOLDER = '?';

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

    /**
     * Bounds for a NUMBER in ascending order. Two bounds are one range, more bounds are several brackets.
     * The replacement lies in the bracket of the original. A lower bound belongs to its bracket, an upper
     * bound to the next one, the highest bound to the last bracket.
     */
    public FieldMapping within(Number... bounds) {
        requireType(ObfuscationType.NUMBER, "within");
        List<BigDecimal> ascendingBounds = Arrays.stream(bounds)
            .map(bound -> new BigDecimal(bound.toString()))
            .collect(Collectors.toUnmodifiableList());
        if (ascendingBounds.size() < 2) {
            throw new IllegalArgumentException("within needs at least two bounds: " + ascendingBounds);
        }
        for (int i = 1; i < ascendingBounds.size(); i++) {
            if (ascendingBounds.get(i - 1).compareTo(ascendingBounds.get(i)) >= 0) {
                throw new IllegalArgumentException("the bounds of within must be ascending: " + ascendingBounds);
            }
        }
        this.bounds = ascendingBounds;
        return this;
    }

    public List<BigDecimal> getBounds() {
        return bounds;
    }

    /**
     * Pattern for the type PATTERN: # is replaced by a digit, ? by an upper case letter, every other
     * character is written as it is.
     */
    public FieldMapping withPattern(String pattern) {
        requireType(ObfuscationType.PATTERN, "withPattern");
        if (pattern.indexOf(DIGIT_PLACEHOLDER) < 0 && pattern.indexOf(LETTER_PLACEHOLDER) < 0) {
            throw new IllegalArgumentException("the pattern needs at least one " + DIGIT_PLACEHOLDER + " or "
                + LETTER_PLACEHOLDER + ": '" + pattern + "'");
        }
        this.pattern = pattern;
        return this;
    }

    public Optional<String> findPattern() {
        return Optional.ofNullable(pattern);
    }

    /**
     * Regular expression for the type REGEX_REPLACE. Without groups every match is replaced, with groups
     * only the text of the groups.
     */
    public FieldMapping withRegex(String regex) {
        requireType(ObfuscationType.REGEX_REPLACE, "withRegex");
        try {
            this.regex = Pattern.compile(regex);
        } catch (PatternSyntaxException e) {
            throw new IllegalArgumentException("the regular expression of field " + field + " is not valid: " + e.getMessage(), e);
        }
        return this;
    }

    public Optional<Pattern> findRegex() {
        return Optional.ofNullable(regex);
    }

    /**
     * The group with this number is replaced like a field of the given type.
     */
    public FieldMapping group(int number, ObfuscationType type) {
        return group(number, new FieldMapping(field + "#" + number, type));
    }

    /**
     * The group with this number is replaced like a field with the given mapping. A mapping with the field
     * name or content group of a column gives the group the replacement of that column.
     */
    public FieldMapping group(int number, FieldMapping groupMapping) {
        requireType(ObfuscationType.REGEX_REPLACE, "group");
        if (regex == null) {
            throw new IllegalStateException("set the expression of field " + field + " with withRegex before its groups");
        }
        int groupCount = regex.matcher("").groupCount();
        if (number < 1 || number > groupCount) {
            throw new IllegalArgumentException("the expression of field " + field + " has no group " + number
                + ", it has " + groupCount + " groups");
        }
        if (groupMapping.getObfuscationType() == ObfuscationType.REGEX_REPLACE || groupMapping.hasExplicitFilter()) {
            throw new IllegalArgumentException("group " + number + " of field " + field
                + " cannot have the type REGEX_REPLACE or a condition");
        }
        groupMappings.put(number, groupMapping);
        return this;
    }

    public Map<Integer, FieldMapping> getGroupMappings() {
        return groupMappings;
    }

    private void requireType(ObfuscationType requiredType, String setting) {
        if (obfuscationType != requiredType) {
            throw new IllegalArgumentException(setting + " is only allowed for the type " + requiredType
                + ", field " + field + " has the type " + obfuscationType);
        }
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
