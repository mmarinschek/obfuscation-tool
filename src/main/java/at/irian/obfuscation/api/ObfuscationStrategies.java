package at.irian.obfuscation.api;

import groovy.lang.Closure;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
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
        List<String> domainParts = splitIntoParts(domainPart, useRecTld ? 4 : 3);
        String obfuscatedLocalPart = obfuscatedFirstName.toString().toLowerCase() + "." + obfuscatedLastName.toString().toLowerCase();
        String adjective = convertToEmailString(getSyntheticName(context, domainParts.get(0), SyntheticNames.CREATIVE_ADJECTIVES));
        String syntheticDomain = getSyntheticName(context, domainParts.get(1), SyntheticNames.DOMAIN_NAMES);
        String tld = getSyntheticName(context, domainParts.get(2), SyntheticNames.TLD);
        String domainPrefix = adjective + "." + syntheticDomain + "." + tld;
        String domain = useRecTld ? domainPrefix + "." + getSyntheticName(context, domainParts.get(3), SyntheticNames.REC_TLD) : domainPrefix;
        return cutToMaxLength(obfuscatedLocalPart + "@" + domain, context.maxLengthForCurrentField());
    }

    private static List<String> splitIntoParts(String domainPart, @SuppressWarnings("SameParameterValue") int numParts) {
        if (domainPart.length() < numParts) {
            throw new IllegalArgumentException("Domain part must have at least " + numParts + " characters");
        }

        int len = domainPart.length();
        int base = len / numParts;
        int rem = len % numParts;

        List<Integer> sizes = new ArrayList<>(numParts);
        for (int i = 0; i < numParts; i++) {
            sizes.add(base + (i < rem ? 1 : 0));
        }

        List<String> parts = new ArrayList<>(numParts);
        int index = 0;
        for (int size : sizes) {
            parts.add(domainPart.substring(index, index + size));
            index += size;
        }

        return parts;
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
        //keep this around for reference - this is how we could encode stuff which does not have to be readable
        //return hashToHex(companyName);
        Objects.requireNonNull(companyName, "companyName");
        String[] parts = Utils.splitIntoParts(companyName.toString(), 4);

        String firstName = getSyntheticName(context, parts[0], SyntheticNames.FIRST_NAMES);
        String lastName = getSyntheticName(context, parts[1], SyntheticNames.LAST_NAMES);
        String creativeAdjective = getSyntheticName(context, parts[2], SyntheticNames.CREATIVE_ADJECTIVES);
        String companyEnding = getSyntheticName(context, parts[3], SyntheticNames.COMPANY_ENDINGS);

        String obfuscatedCompanyName = String.format("%s %s %s %s", firstName, lastName, creativeAdjective, companyEnding);
        context.registerIfIdValuePresent(ObfuParam.ObfuscatedCompanyName.toString(), obfuscatedCompanyName);
        return cutToMaxLength(obfuscatedCompanyName, context.maxLengthForCurrentField());
    }

    public static String obfuscateStreetName(ObfuscationContext context, Object streetName) {
        Objects.requireNonNull(streetName, "streetName");
        String[] parts = Utils.splitIntoParts(streetName.toString(), 3);

        String firstName = getSyntheticName(context, parts[0], SyntheticNames.FIRST_NAMES);
        String lastName = getSyntheticName(context, parts[1], SyntheticNames.LAST_NAMES);
        Country country = pickCountry(context, streetName.toString());
        String streetWord = getSyntheticName(context, parts[2], country.getStreetWords());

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

    public static String obfuscateWithRegex(ObfuscationContext context, Object value, String regex) {
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(value.toString());
        if (matcher.find()) {
            String matchedSubstring = matcher.group();
            String obfuscatedSubstring = hashToHex(context, matchedSubstring);
            return value.toString().replace(matchedSubstring, obfuscatedSubstring);
        }
        return cutToMaxLength(value.toString(), context.maxLengthForCurrentField());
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
    private static final char DIGIT_PLACEHOLDER = '#';
    private static final char LETTER_PLACEHOLDER = '?';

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

    private static String getSyntheticName(ObfuscationContext context, String input, java.util.List<String> nameList) {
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

    private static String hashToHex(ObfuscationContext context, String input) {
        BigInteger hashInt = computeHmacHash(input, context.getHashSeed());
        return hashInt.toString(16);  // Convert BigInteger to hex string
    }
}
