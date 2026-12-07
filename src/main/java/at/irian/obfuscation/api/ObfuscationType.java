package at.irian.obfuscation.api;

import java.util.function.BiFunction;

public enum ObfuscationType {

    EMAIL(ObfuscationStrategies::obfuscateEmail, true),

    FIRST_NAME(ObfuscationStrategies::obfuscateFirstName, false),

    USERNAME(ObfuscationStrategies::obfuscateUsername, false),

    LAST_NAME(ObfuscationStrategies::obfuscateLastName, false),

    COMPANY_NAME(ObfuscationStrategies::obfuscateCompanyName, false),

    STREET_NAME(ObfuscationStrategies::obfuscateStreetName, false),

    CITY_NAME(ObfuscationStrategies::obfuscateCityName, false),

    ZIP_CODE(ObfuscationStrategies::obfuscateZipCode, false),

    STREET_NO(ObfuscationStrategies::obfuscateStreetNo, false),

    COMPANY_NAME_SHORT(ObfuscationStrategies::obfuscateShortCompanyName, false),

    REGEX_REPLACE((context, input) -> {
        String[] parts = input.toString().split("::");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid input for regexReplace. Expected format: 'regex::value'");
        }
        String regex = parts[0];
        String value = parts[1];
        return ObfuscationStrategies.obfuscateWithRegex(context, value, regex);
    }, false),

    TEL_NUMBER(ObfuscationStrategies::obfuscateTelephoneNumber, false),

    FIXED(ObfuscationStrategies::obfuscateByFixedReplacement, false),

    NONE((context, input) -> input, false);

    private final BiFunction<ObfuscationContext, Object, Object> strategy;
    private final boolean valueUniqueByDefault;

    ObfuscationType(BiFunction<ObfuscationContext, Object, Object> strategy, boolean valueUniqueByDefault) {
        this.strategy = strategy;
        this.valueUniqueByDefault = valueUniqueByDefault;
    }

    public Object obfuscate(ObfuscationContext context, Object input) {
        return strategy.apply(context, input);
    }

    public boolean isValueUniqueByDefault() {
        return valueUniqueByDefault;
    }
}
