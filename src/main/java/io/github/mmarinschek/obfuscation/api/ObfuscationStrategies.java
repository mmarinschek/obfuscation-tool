package io.github.mmarinschek.obfuscation.api;

import groovy.lang.Closure;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ObfuscationStrategies {

    public static String obfuscateEmail(ObfuscationContext context, Object emailObj) {
        String email = Objects.requireNonNull(emailObj, "email").toString();

        if (!email.contains("@")) {
            throw new IllegalArgumentException("email must contain @: " + email);
        }

        String[] emailParts = email.split("@", 2);
        String localPart = emailParts[0];
        String domainPart = emailParts[1];

        //first, try the context
        Object obfuscatedFirstName = context.findCurrentRegisteredValue(ObfuParam.ObfuscatedFirstName.toString()).orElse(null);
        Object obfuscatedLastName = context.findCurrentRegisteredValue(ObfuParam.ObfuscatedLastName.toString()).orElse(null);

        //second, try to parse
        if(obfuscatedFirstName == null || obfuscatedLastName == null) {
            if (localPart.contains(".")) {
                String[] nameParts = localPart.split("\\.");
                if (nameParts.length == 2) {
                    obfuscatedFirstName = ObfuscationStrategies.obfuscateFirstName(context,
                        capitalizeFirstLetter(nameParts[0]));
                    obfuscatedLastName = ObfuscationStrategies.obfuscateLastName(context,
                        capitalizeFirstLetter(nameParts[1]));
                }
            }
        }

        //third, if we find nothing, just do some obfuscation with the parts we have
        if(obfuscatedFirstName == null || obfuscatedLastName == null) {
            obfuscatedFirstName = getSyntheticName(context, "firstName"+localPart, SyntheticNames.FIRST_NAMES);
            obfuscatedLastName = getSyntheticName(context, "lastName"+localPart, SyntheticNames.LAST_NAMES);
        }

        boolean useRecTld = domainPart.length() >= 4; //some emails are even less long than 4 letters after the @, sad story
        String obfuscatedLocalPart = obfuscatedFirstName.toString().toLowerCase() + "." + obfuscatedLastName.toString().toLowerCase();
        String adjective = convertToEmailString(getSyntheticName(context, "domainAdjective:" + domainPart, SyntheticNames.CREATIVE_ADJECTIVES));
        String syntheticDomain = getSyntheticName(context, "domainName:" + domainPart, SyntheticNames.DOMAIN_NAMES);
        String tld = getSyntheticName(context, "domainTld:" + domainPart, SyntheticNames.TLD);
        String domainPrefix = adjective + "." + syntheticDomain + "." + tld;
        String domain = useRecTld ? domainPrefix + "." + getSyntheticName(context, "domainRecTld:" + domainPart, SyntheticNames.REC_TLD) : domainPrefix;
        return cutToMaxLength(obfuscatedLocalPart + "@" + domain, context.maxLengthForCurrentField());
    }

    private static String convertToEmailString(String string) {
        String[] parts = string.trim().toLowerCase().split("\\s+");
        StringBuilder emailBuilder = new StringBuilder();

        for (int i = 0; i < parts.length; i++) {
            String cleaned = parts[i].replaceAll("[^a-z0-9]", "");
            if (!cleaned.isEmpty()) {
                emailBuilder.append(cleaned);
                if (i < parts.length - 1) {
                    emailBuilder.append('-');
                }
            }
        }

        return emailBuilder.toString();
    }

    private static String capitalizeFirstLetter(String input) {
        if (input == null || input.isEmpty()) {
            return input;  // Return as is if null or empty
        }
        return input.substring(0, 1).toUpperCase() + input.substring(1).toLowerCase();
    }

    public static String obfuscateFirstName(ObfuscationContext context, Object firstName) {
        String obfuscatedFirstName = getSyntheticName(context, firstName.toString(), SyntheticNames.FIRST_NAMES);
        context.registerIfIdValuePresent(ObfuParam.ObfuscatedFirstName.toString(), obfuscatedFirstName);
        return obfuscatedFirstName;
    }

    public static String obfuscateLastName(ObfuscationContext context, Object lastName) {
        String obfuscatedLastName = getSyntheticName(context, lastName.toString(), SyntheticNames.LAST_NAMES);
        context.registerIfIdValuePresent(ObfuParam.ObfuscatedLastName.toString(), obfuscatedLastName);
        return obfuscatedLastName;
    }

    public static String obfuscateCityName(ObfuscationContext context, Object cityName) {
        Country country = pickCountry(context, cityName.toString());
        return getSyntheticName(context, cityName.toString(), country.getCities());
    }

    private static Country pickCountry(ObfuscationContext context, String input) {
        List<Country> countries = context.countriesForCurrentField();
        String countryKey = context.findCountryKey().orElse(input);
        return countries.get(hashToIndex(context, "country:" + countryKey, countries.size()));
    }

    public static String obfuscateCountryCode(ObfuscationContext context, Object countryCode) {
        return pickCountry(context, countryCode.toString()).name();
    }

    @SuppressWarnings("unused")
    public static String obfuscateCompanyName(ObfuscationContext context, Object companyName) {
        String original = Objects.requireNonNull(companyName, "companyName").toString();

        String firstName = getSyntheticName(context, "companyFirstName:" + original, SyntheticNames.FIRST_NAMES);
        String lastName = getSyntheticName(context, "companyLastName:" + original, SyntheticNames.LAST_NAMES);
        String creativeAdjective = getSyntheticName(context, "companyAdjective:" + original, SyntheticNames.CREATIVE_ADJECTIVES);
        String companyEnding = getSyntheticName(context, "companyEnding:" + original, SyntheticNames.COMPANY_ENDINGS);

        String obfuscatedCompanyName = String.format("%s %s %s %s", firstName, lastName, creativeAdjective, companyEnding);
        context.registerIfIdValuePresent(ObfuParam.ObfuscatedCompanyName.toString(), obfuscatedCompanyName);
        return cutToMaxLength(obfuscatedCompanyName, context.maxLengthForCurrentField());
    }

    public static String obfuscateStreetName(ObfuscationContext context, Object streetName) {
        String original = Objects.requireNonNull(streetName, "streetName").toString();

        String firstName = getSyntheticName(context, "streetFirstName:" + original, SyntheticNames.FIRST_NAMES);
        String lastName = getSyntheticName(context, "streetLastName:" + original, SyntheticNames.LAST_NAMES);
        Country country = pickCountry(context, original);
        String streetWord = getSyntheticName(context, "streetWord:" + original, country.getStreetWords());

        String obfuscatedStreetName = country.getStreetWordPosition() == Country.StreetWordPosition.BEFORE_NAME
            ? String.format("%s %s %s", streetWord, firstName, lastName)
            : String.format("%s %s %s", firstName, lastName, streetWord);
        return cutToMaxLength(obfuscatedStreetName, context.maxLengthForCurrentField());
    }

    @SuppressWarnings("unused")
    public static String obfuscateShortCompanyName(ObfuscationContext context, Object companyShortName) {

        Optional<Object> currentRegisteredValue = context.findCurrentRegisteredValue(ObfuParam.ObfuscatedCompanyName.toString());

        if(currentRegisteredValue.isPresent()) {
            String shortName = shortNameOf(currentRegisteredValue.get().toString());
            return cutToMaxLength(shortName, context.maxLengthForCurrentField());
        }
        else {
            return obfuscateCompanyName(context, companyShortName);
        }
    }

    private static String shortNameOf(String obfuscatedCompanyName) {
        if (obfuscatedCompanyName.length() <= 10) {
            return obfuscatedCompanyName;
        }

        StringBuilder shortNameBuilder = new StringBuilder();
        String[] words = obfuscatedCompanyName.split("\\s+");

        for (String word : words) {
            if (!word.isEmpty()) {
                shortNameBuilder.append(word.charAt(0));
            }
        }

        if (shortNameBuilder.length() > 2) {
            return shortNameBuilder.toString();
        }

        return obfuscatedCompanyName.substring(0, 10);
    }

    /**
     * Replaces the text that the expression of the field mapping matches: every match, or the groups of
     * every match if the expression has groups. A digit becomes a digit and a letter a letter of the same
     * case, chosen by the hash of the replaced text, so the same text gets the same replacement in every
     * value. Other characters and the text outside the matches stay.
     */
    public static String obfuscateWithRegex(ObfuscationContext context, Object value) {
        String field = context.getCurrentFieldMapping().getField();
        Pattern regex = context.getCurrentFieldMapping().findRegex().orElseThrow(() -> new IllegalStateException(
            "field " + field + " has the type REGEX_REPLACE and needs an expression, set it with withRegex"));
        if (!(value instanceof String)) {
            throw new IllegalArgumentException("field " + field + " has the type REGEX_REPLACE, but contains a value of"
                + " the type " + value.getClass().getSimpleName() + " and not text");
        }
        String text = (String) value;
        FieldMapping mapping = context.getCurrentFieldMapping();
        BitSet characterWise = new BitSet();
        List<TypedGroup> typedGroups = new ArrayList<>();
        collectPartsToReplace(mapping, regex.matcher(text), characterWise, typedGroups);
        if (characterWise.isEmpty() && typedGroups.isEmpty()) {
            return text;
        }
        context.registerMatchOfCurrentFieldMapping();

        Map<Integer, Integer> endByStart = new TreeMap<>();
        Map<Integer, String> replacementByStart = new HashMap<>();
        for (int start = characterWise.nextSetBit(0); start >= 0; ) {
            int end = characterWise.nextClearBit(start);
            endByStart.put(start, end);
            replacementByStart.put(start, sameKindOfCharacters(context, text.substring(start, end)));
            start = characterWise.nextSetBit(end);
        }
        for (TypedGroup group : typedGroups) {
            endByStart.put(group.start, group.end);
            replacementByStart.put(group.start, replacementOfGroup(context, mapping, group, text));
        }

        StringBuilder result = new StringBuilder();
        int position = 0;
        for (Map.Entry<Integer, Integer> part : endByStart.entrySet()) {
            result.append(text, position, part.getKey()).append(replacementByStart.get(part.getKey()));
            position = part.getValue();
        }
        return result.append(text, position, text.length()).toString();
    }

    private static final class TypedGroup {
        private final int number;
        private final int start;
        private final int end;
        private final FieldMapping mapping;

        private TypedGroup(int number, int start, int end, FieldMapping mapping) {
            this.number = number;
            this.start = start;
            this.end = end;
            this.mapping = mapping;
        }
    }

    private static void collectPartsToReplace(FieldMapping mapping, Matcher matcher, BitSet characterWise,
                                              List<TypedGroup> typedGroups) {
        BitSet typed = new BitSet();
        while (matcher.find()) {
            if (matcher.groupCount() == 0) {
                characterWise.set(matcher.start(), matcher.end());
            }
            for (int number = 1; number <= matcher.groupCount(); number++) {
                int start = matcher.start(number);
                int end = matcher.end(number);
                if (start < 0 || start == end) {
                    continue;
                }
                FieldMapping groupMapping = mapping.getGroupMappings().get(number);
                if (groupMapping == null) {
                    characterWise.set(start, end);
                } else {
                    if (!typed.get(start, end).isEmpty()) {
                        throw groupInsideAnotherGroup(mapping, number);
                    }
                    typed.set(start, end);
                    typedGroups.add(new TypedGroup(number, start, end, groupMapping));
                }
            }
        }
        for (TypedGroup group : typedGroups) {
            if (!characterWise.get(group.start, group.end).isEmpty()) {
                throw groupInsideAnotherGroup(mapping, group.number);
            }
        }
    }

    private static IllegalStateException groupInsideAnotherGroup(FieldMapping mapping, int number) {
        return new IllegalStateException("group " + number + " of field " + mapping.getField() + " has a type and"
            + " overlaps another group. Write the other group without capturing, as (?:...)");
    }

    /**
     * The group is replaced like a field with the mapping of the group. It has no row: the registers by id
     * belong to the columns of the row and are neither read nor written.
     */
    private static String replacementOfGroup(ObfuscationContext context, FieldMapping mapping, TypedGroup group, String text) {
        Map<String, Object> row = context.getCurrentData();
        context.registerCurrentFieldMapping(group.mapping).registerCurrentData(Map.of());
        try {
            Object replacement = group.mapping.getObfuscationType().obfuscate(context, text.substring(group.start, group.end));
            if (replacement == null) {
                throw new IllegalStateException("group " + group.number + " of field " + mapping.getField()
                    + " got no replacement");
            }
            return replacement.toString();
        } finally {
            context.registerCurrentFieldMapping(mapping).registerCurrentData(row);
        }
    }

    /**
     * The texts of the groups with a type, for the calculation of the maximum lengths.
     */
    static void forEachTypedGroup(FieldMapping mapping, String text, BiConsumer<FieldMapping, String> consumer) {
        if (mapping.getGroupMappings().isEmpty() || mapping.findRegex().isEmpty()) {
            return;
        }
        Matcher matcher = mapping.findRegex().get().matcher(text);
        while (matcher.find()) {
            mapping.getGroupMappings().forEach((number, groupMapping) -> {
                if (matcher.start(number) >= 0) {
                    consumer.accept(groupMapping, matcher.group(number));
                }
            });
        }
    }

    private static String sameKindOfCharacters(ObfuscationContext context, String text) {
        BigInteger hash = computeHmacHash("regex:" + text, context.getHashSeed());
        BigInteger letterCount = BigInteger.valueOf(LOWERCASE_CHARS.length());
        StringBuilder result = new StringBuilder();
        for (char character : text.toCharArray()) {
            if (character >= '0' && character <= '9') {
                result.append(hash.mod(BigInteger.TEN).intValue());
                hash = hash.divide(BigInteger.TEN);
            } else if (character >= 'a' && character <= 'z') {
                result.append(LOWERCASE_CHARS.charAt(hash.mod(letterCount).intValue()));
                hash = hash.divide(letterCount);
            } else if (character >= 'A' && character <= 'Z') {
                result.append(Character.toUpperCase(LOWERCASE_CHARS.charAt(hash.mod(letterCount).intValue())));
                hash = hash.divide(letterCount);
            } else {
                result.append(character);
            }
        }
        return result.toString();
    }

    public static Object obfuscateByFixedReplacement(ObfuscationContext context, Object value) {

        Object fixedReplacement = context.getCurrentFieldMapping().getParam(ObfuParam.fixedReplacement);

        if (fixedReplacement instanceof Closure) {
            @SuppressWarnings("unchecked")
            Closure<Object> closure = (Closure<Object>) fixedReplacement;

            fixedReplacement = closure.call(context.getCurrentData(), context);
        }

        if(context.isAssertTypeFits()) {
            if (fixedReplacement != null) {
                if (fixedReplacement instanceof String && !(value instanceof String)) {
                    throw new IllegalStateException("if value is a string, fixed replacement must be a string as well - fixedReplacement: " + fixedReplacement + " value : " + value);
                }
                if (fixedReplacement instanceof Number && !(value instanceof Number)) {
                    throw new IllegalStateException("if value is a number, fixed replacement must be a number as well - fixedReplacement: " + fixedReplacement + " value : " + value);
                }
            }
        }
        return fixedReplacement;
    }

    static final String LOWERCASE_CHARS = "abcdefghijklmnopqrstuvwxyz";
    static final String FULL_CHARSET = "0123456789"+LOWERCASE_CHARS;
    private static final int MAX_DIGITS_OF_PHONE_NUMBER = 15;
    private static final char DIGIT_PLACEHOLDER = FieldMapping.DIGIT_PLACEHOLDER;
    private static final char LETTER_PLACEHOLDER = FieldMapping.LETTER_PLACEHOLDER;

    public static Object obfuscateByPattern(ObfuscationContext context, Object value) {
        String field = context.getCurrentFieldMapping().getField();
        String pattern = context.getCurrentFieldMapping().findPattern().orElseThrow(() -> new IllegalStateException(
            "field " + field + " has the type PATTERN and needs a pattern, set it with withPattern"));
        String replacement = fillPattern(context, value.toString(), pattern);

        if (value instanceof String) {
            return replacement;
        }
        if (!replacement.chars().allMatch(Character::isDigit)) {
            throw new IllegalStateException("field " + field + " contains a number, so its pattern must consist of "
                + DIGIT_PLACEHOLDER + " only: '" + pattern + "'");
        }
        return adaptToType(replacement, value);
    }

    /**
     * Without bounds the replacement has the digit count of the original. With bounds it lies in the bracket
     * of the original. The decimals and the kind of the original (text, whole number, decimal) are kept.
     * Messages do not contain the original value.
     */
    public static Object obfuscateNumber(ObfuscationContext context, Object value) {
        FieldMapping mapping = context.getCurrentFieldMapping();
        BigDecimal original = toDecimal(value, mapping.getField());
        int scale = Math.max(original.scale(), 0);
        BigInteger hash = computeHmacHash("number:" + original.toPlainString(), context.getHashSeed());

        BigInteger unscaledReplacement = mapping.getBounds().isEmpty()
            ? withTheDigitCountOf(original.setScale(scale).unscaledValue(), hash)
            : withinTheBracketOf(original, scale, mapping, hash);

        return numberOfTheKindOf(value, new BigDecimal(unscaledReplacement, scale));
    }

    private static BigDecimal toDecimal(Object value, String field) {
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number || value instanceof String) {
            try {
                return new BigDecimal(value.toString());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("field " + field + " has the type NUMBER, but contains a value that is"
                    + " not a number");
            }
        }
        throw new IllegalArgumentException("field " + field + " has the type NUMBER, but contains a value of the type "
            + value.getClass().getSimpleName());
    }

    private static BigInteger withTheDigitCountOf(BigInteger unscaledOriginal, BigInteger hash) {
        int digitCount = unscaledOriginal.abs().toString().length();
        BigInteger nine = BigInteger.valueOf(9);
        StringBuilder digits = new StringBuilder().append(hash.mod(nine).intValue() + 1);
        BigInteger remainder = hash.divide(nine);
        for (int i = 1; i < digitCount; i++) {
            digits.append(remainder.mod(BigInteger.TEN).intValue());
            remainder = remainder.divide(BigInteger.TEN);
        }
        BigInteger replacement = new BigInteger(digits.toString());
        return unscaledOriginal.signum() < 0 ? replacement.negate() : replacement;
    }

    private static BigInteger withinTheBracketOf(BigDecimal original, int scale, FieldMapping mapping, BigInteger hash) {
        List<BigDecimal> bounds = mapping.getBounds();
        int lastBound = bounds.size() - 1;
        if (original.compareTo(bounds.get(0)) < 0 || original.compareTo(bounds.get(lastBound)) > 0) {
            throw new IllegalStateException("field " + mapping.getField() + " contains a value outside the bounds "
                + bounds + " of its field mapping");
        }
        int upper = 1;
        while (upper < lastBound && original.compareTo(bounds.get(upper)) >= 0) {
            upper++;
        }
        BigInteger lowest = bounds.get(upper - 1).setScale(scale, RoundingMode.CEILING).unscaledValue();
        BigInteger highest = upper == lastBound
            ? bounds.get(upper).setScale(scale, RoundingMode.FLOOR).unscaledValue()
            : bounds.get(upper).setScale(scale, RoundingMode.CEILING).unscaledValue().subtract(BigInteger.ONE);
        BigInteger count = highest.subtract(lowest).add(BigInteger.ONE);
        return lowest.add(hash.mod(count));
    }

    private static Object numberOfTheKindOf(Object original, BigDecimal replacement) {
        if (original instanceof String) {
            return replacement.toPlainString();
        }
        if (original instanceof BigDecimal) {
            return replacement;
        }
        if (original instanceof Double || original instanceof Float) {
            return replacement.doubleValue();
        }
        BigInteger wholeNumber = replacement.toBigIntegerExact();
        if (wholeNumber.bitLength() < Integer.SIZE) {
            return wholeNumber.intValue();
        }
        if (wholeNumber.bitLength() < Long.SIZE) {
            return wholeNumber.longValue();
        }
        return wholeNumber;
    }

    public static String obfuscateUsername(ObfuscationContext context, Object username) {
        Objects.requireNonNull(username, "username");

        BigInteger hashInt = computeHmacHash(username.toString(), context.getHashSeed());

        StringBigIntegerPair firstChar = generateObfuscatedString(hashInt, LOWERCASE_CHARS, 1);
        StringBigIntegerPair remainingChars = generateObfuscatedString(firstChar.remainder, FULL_CHARSET, 19);

        String obfuscatedString = firstChar.result + remainingChars.result;
        context.registerIfIdValuePresent(ObfuParam.ObfuscatedUserName.toString(), obfuscatedString);
        return obfuscatedString;
    }

    public static String obfuscateTelephoneNumber(ObfuscationContext context, Object phoneNumberObj) {
        Objects.requireNonNull(phoneNumberObj, "phoneNumber");
        String phoneNumber = phoneNumberObj.toString();

        String callingCode = pickCountry(context, phoneNumber).getCallingCode();
        int digitsAfterPlus = Math.min(context.maxLengthForCurrentField() - 1, MAX_DIGITS_OF_PHONE_NUMBER);
        int nationalDigits = Math.max(digitsAfterPlus - callingCode.length(), 0);

        String syntheticNumber = "+" + callingCode + generateSyntheticNumber(context, phoneNumber, nationalDigits);

        return cutToMaxLength(syntheticNumber, context.maxLengthForCurrentField());
    }

    public static Object obfuscateZipCode(ObfuscationContext context, Object zipCode) {
        String zipPattern = pickCountry(context, zipCode.toString()).getZipPattern();

        if (zipCode instanceof String) {
            return cutToMaxLength(fillPattern(context, zipCode.toString(), zipPattern), context.maxLengthForCurrentField());
        }

        int digitCount = (int) zipPattern.chars().filter(c -> c == DIGIT_PLACEHOLDER).count();
        return adaptToType(generateSyntheticNumber(context, zipCode.toString(), digitCount), zipCode);
    }

    private static String fillPattern(ObfuscationContext context, String input, String pattern) {
        BigInteger hashInt = computeHmacHash(input, context.getHashSeed());
        StringBuilder result = new StringBuilder();

        for (char patternChar : pattern.toCharArray()) {
            if (patternChar == DIGIT_PLACEHOLDER) {
                result.append(hashInt.mod(BigInteger.TEN).intValue());
                hashInt = hashInt.divide(BigInteger.TEN);
            } else if (patternChar == LETTER_PLACEHOLDER) {
                BigInteger letterCount = BigInteger.valueOf(LOWERCASE_CHARS.length());
                result.append(Character.toUpperCase(LOWERCASE_CHARS.charAt(hashInt.mod(letterCount).intValue())));
                hashInt = hashInt.divide(letterCount);
            } else {
                result.append(patternChar);
            }
        }

        return result.toString();
    }

    public static Object obfuscateStreetNo(ObfuscationContext context, Object streetNo) {
        String streetNoAsString = generateSyntheticNumber(context, streetNo.toString(), 3);
        return adaptToType(streetNoAsString, streetNo);
    }

    private static Object adaptToType(String value, Object typeTemplate) {
        if (typeTemplate instanceof String) {
            return value;
        }
        else if (typeTemplate instanceof Long) {
            return Long.parseLong(value);
        }
        else if (typeTemplate instanceof Integer) {
            return Integer.parseInt(value);
        }
        else if (typeTemplate instanceof Double) {
            return Double.parseDouble(value);
        }
        else if (typeTemplate instanceof BigDecimal) {
            return new BigDecimal(value);
        }
        else if (typeTemplate instanceof BigInteger) {
            return new BigInteger(value);
        }
        else {
            throw new IllegalStateException("Unsupported type: " + typeTemplate.getClass().getName());
        }
    }

    private static String generateSyntheticNumber(ObfuscationContext context, String input, int maxLength) {
        BigInteger hashInt = computeHmacHash(input, context.getHashSeed());
        StringBuilder obfuscatedNumber = new StringBuilder();

        for (int i = 0; i < maxLength; i++) {
            int digit = hashInt.mod(BigInteger.TEN).intValue(); // Extract a digit (0-9)
            obfuscatedNumber.append(digit);
            hashInt = hashInt.divide(BigInteger.TEN); // Shift the hash
        }

        return obfuscatedNumber.toString();
    }

    private static BigInteger computeHmacHash(String data, String key) {
        try {
            Mac sha256Hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            sha256Hmac.init(secretKeySpec);

            byte[] hashBytes = sha256Hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return new BigInteger(1, hashBytes);  // 1 for positive BigInteger
        } catch (Exception e) {
            throw new RuntimeException("Error computing HMAC-SHA256", e);
        }
    }

    private static String getSyntheticName(ObfuscationContext context, String input, List<String> nameList) {
        int index = hashToIndex(context, input, nameList.size());
        return cutToMaxLength(nameList.get(index), context.maxLengthForCurrentField());
    }

    private static int hashToIndex(ObfuscationContext context, String input, int size) {
        BigInteger hashInt = computeHmacHash(input, context.getHashSeed());
        return hashInt.mod(BigInteger.valueOf(size)).intValue();
    }

    private static class StringBigIntegerPair {
        private final String result;
        private final BigInteger remainder;

        public StringBigIntegerPair(String result, BigInteger remainder) {
            this.result = result;
            this.remainder = remainder;
        }

        @Override
        public boolean equals(Object o) {
            if (o == null || getClass() != o.getClass()) return false;

            StringBigIntegerPair that = (StringBigIntegerPair) o;
            return Objects.equals(result, that.result) && Objects.equals(remainder, that.remainder);
        }

        @Override
        public int hashCode() {
            int result1 = Objects.hashCode(result);
            result1 = 31 * result1 + Objects.hashCode(remainder);
            return result1;
        }
    }

    private static StringBigIntegerPair generateObfuscatedString(BigInteger value, String charset, int length) {
        if (charset == null || charset.isEmpty()) {
            throw new IllegalArgumentException("Charset must contain at least one character.");
        }

        StringBuilder obfuscatedChars = new StringBuilder();
        BigInteger remainder = value;

        for (int i = 0; i < length; i++) {
            int mod = remainder.mod(BigInteger.valueOf(charset.length())).intValue();
            obfuscatedChars.insert(0, charset.charAt(mod));
            remainder = remainder.divide(BigInteger.valueOf(charset.length()));
        }

        return new StringBigIntegerPair(obfuscatedChars.toString(), remainder);
    }

    private static String cutToMaxLength(String str, int maxLength) {
        return str.length() > maxLength ? str.substring(0, maxLength) : str;
    }
}
