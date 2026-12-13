package io.github.mmarinschek.obfuscation.api;

import java.util.function.BiFunction;

public enum ObfuscationType {

    EMAIL(ObfuscationStrategies::obfuscateEmail, true, false),

    FIRST_NAME(ObfuscationStrategies::obfuscateFirstName, false, false),

    USERNAME(ObfuscationStrategies::obfuscateUsername, false, false),

    LAST_NAME(ObfuscationStrategies::obfuscateLastName, false, false),

    COMPANY_NAME(ObfuscationStrategies::obfuscateCompanyName, false, false),

    STREET_NAME(ObfuscationStrategies::obfuscateStreetName, false, true),

    CITY_NAME(ObfuscationStrategies::obfuscateCityName, false, true),

    ZIP_CODE(ObfuscationStrategies::obfuscateZipCode, false, true),

    COUNTRY_CODE(ObfuscationStrategies::obfuscateCountryCode, false, true),

    STREET_NO(ObfuscationStrategies::obfuscateStreetNo, false, false),

    COMPANY_NAME_SHORT(ObfuscationStrategies::obfuscateShortCompanyName, false, false),

    REGEX_REPLACE((context, input) -> {
        String[] parts = input.toString().split("::");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid input for regexReplace. Expected format: 'regex::value'");
        }
        String regex = parts[0];
        String value = parts[1];
        return ObfuscationStrategies.obfuscateWithRegex(context, value, regex);
    }, false, false),

    TEL_NUMBER(ObfuscationStrategies::obfuscateTelephoneNumber, false, true),

    NUMBER(ObfuscationStrategies::obfuscateNumber, false, false),

    PATTERN(ObfuscationStrategies::obfuscateByPattern, false, false),

    FIXED(ObfuscationStrategies::obfuscateByFixedReplacement, false, false),

    NONE((context, input) -> input, false, false);

    private final BiFunction<ObfuscationContext, Object, Object> strategy;
    private final boolean valueUniqueByDefault;
    private final boolean countrySpecific;

    ObfuscationType(BiFunction<ObfuscationContext, Object, Object> strategy, boolean valueUniqueByDefault,
                    boolean countrySpecific) {
        this.strategy = strategy;
        this.valueUniqueByDefault = valueUniqueByDefault;
        this.countrySpecific = countrySpecific;
    }

    public Object obfuscate(ObfuscationContext context, Object input) {
        return strategy.apply(context, input);
    }

    public boolean isValueUniqueByDefault() {
        return valueUniqueByDefault;
    }

    public boolean isCountrySpecific() {
        return countrySpecific;
    }
}
