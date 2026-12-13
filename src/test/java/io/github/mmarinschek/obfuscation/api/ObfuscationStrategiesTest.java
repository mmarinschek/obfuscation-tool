package io.github.mmarinschek.obfuscation.api;

import groovy.lang.Closure;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.*;

public class ObfuscationStrategiesTest {

    Logger logger = Logger.getLogger(ObfuscationStrategiesTest.class.getName());

    @Test
    public void testObfuscateEmail1() {
        String email = "test@example.com";
        String obfuscatedEmail = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), email);
        assertThat(email).isNotEqualTo(obfuscatedEmail);
    }

    @Test
    public void testObfuscateEmail_withParsing() {
        String email = "first.last@example.com";
        String obfuscatedEmail = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), email);
        assertThat(email).isNotEqualTo(obfuscatedEmail);
        String obfuscFirstNameForEmail = ObfuscationStrategies.obfuscateFirstName(ObfuscationContext.empty(), "First").toLowerCase();
        String obfuscLastNameForEmail = ObfuscationStrategies.obfuscateLastName(ObfuscationContext.empty(), "Last").toLowerCase();
        assertThat(obfuscatedEmail).startsWith(obfuscFirstNameForEmail+"."+obfuscLastNameForEmail);
    }

    @Test
    public void testObfuscateEmail2() {
        String email = "test1@example.com";
        String obfuscatedEmail = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(),email);
        assertThat(email).isNotEqualTo(obfuscatedEmail);
    }

    @Test
    public void testObfuscateEmail3() {
        String email = "test@example1.com";
        String obfuscatedEmail = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), email);
        assertThat(email).isNotEqualTo(obfuscatedEmail);
    }

    @Test
    public void testObfuscateTwoEmailsTwoTimes() {
        String email1 = "test@example.com";
        String obfuscatedEmail1 = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), email1);
        String email2 = "test1@example.com";
        String obfuscatedEmail2 = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), email2);
        assertThat(obfuscatedEmail1).isNotEqualTo(obfuscatedEmail2);

        String obfuscatedEmail1_again = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), email1);
        assertThat(obfuscatedEmail1).isEqualTo(obfuscatedEmail1_again);

        String obfuscatedEmail2_again = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), email2);
        assertThat(obfuscatedEmail2).isEqualTo(obfuscatedEmail2_again);
    }

    @Test
    public void testObfuscateFirstName() {
        String firstName = "Maximilian";
        String obfuscatedFirstName = ObfuscationStrategies.obfuscateFirstName(ObfuscationContext.empty(), firstName);

        assertThat(firstName).isNotEqualTo(obfuscatedFirstName);
        assertThat(SyntheticNames.FIRST_NAMES).contains(obfuscatedFirstName);
    }

    @Test
    public void testObfuscateLastName() {
        String lastName = "Mustermann";
        String obfuscatedLastName = ObfuscationStrategies.obfuscateLastName(ObfuscationContext.empty(), lastName);
        assertThat(lastName).isNotEqualTo(obfuscatedLastName);
        assertThat(SyntheticNames.LAST_NAMES).contains(obfuscatedLastName);
    }

    @Test
    public void testObfuscateStreetName() {
        String streetName = "Langstraße";
        String obfuscatedStreetName = ObfuscationStrategies.obfuscateStreetName(ObfuscationContext.empty(), streetName);
        assertThat(streetName).isNotEqualTo(obfuscatedStreetName);
    }

    @Test
    public void testObfuscateZipCode() {
        String zipCode = "30022";
        String obfuscatedZipCode = ObfuscationStrategies.obfuscateZipCode(ObfuscationContext.empty(), zipCode).toString();
        assertThat(zipCode).isNotEqualTo(obfuscatedZipCode);
    }

    @Test
    public void testObfuscateZipCode_numeric() {
        Integer zipCode = 32424;
        Integer obfuscatedZipCode = (Integer) ObfuscationStrategies.obfuscateZipCode(ObfuscationContext.empty(), zipCode);
        assertThat(zipCode).isNotEqualTo(obfuscatedZipCode);
    }

    @Test
    public void testObfuscateUsername() {
        String userName = "usernm";
        String obfuscatedUserName = ObfuscationStrategies.obfuscateUsername(ObfuscationContext.empty(), userName);
        assertThat(userName).isNotEqualTo(obfuscatedUserName);
        assertThat(obfuscatedUserName.length()).isEqualTo(20);
        char firstChar = obfuscatedUserName.charAt(0);
        assertThat(ObfuscationStrategies.LOWERCASE_CHARS).contains(Character.toString(firstChar));
        String remainingChars = obfuscatedUserName.substring(1);
        for (char c : remainingChars.toCharArray()) {
            assertThat(ObfuscationStrategies.FULL_CHARSET).contains(Character.toString(c));
        }
    }

    @Test
    public void testObfuscateUsername_twiceDifferentContextWorks() {
        String userName = "usernm";

        String obfuscatedUserName = ObfuscationStrategies.obfuscateUsername(ObfuscationContext.empty(), userName);
        assertThat(userName).isNotEqualTo(obfuscatedUserName);

        String obfuscatedUserNameAgain = ObfuscationStrategies.obfuscateUsername(ObfuscationContext.empty(), userName);
        assertThat(userName).isNotEqualTo(obfuscatedUserNameAgain);
        assertThat(obfuscatedUserNameAgain).isEqualTo(obfuscatedUserName);
    }

    @Test
    public void testObfuscateUsername_twice() {
        String username = "username1";
        String obfuUsername = ObfuscationStrategies.obfuscateUsername(ObfuscationContext.empty(), username);
        assertThat(obfuUsername).isNotEqualTo(username);
        assertThat(obfuUsername).doesNotContain(username);

        String obfuUsernameAgain = ObfuscationStrategies.obfuscateUsername(ObfuscationContext.empty(), username);
        assertThat(obfuUsernameAgain).isEqualTo(obfuUsername);

        String username2 = username+"1";
        int levenshteinDistanceUnobfuscated = calculateSimplifiedLevenshteinDifference(username, username2);
        assertThat(levenshteinDistanceUnobfuscated).isEqualTo(1);
        String obfuUsername2 = ObfuscationStrategies.obfuscateUsername(ObfuscationContext.empty(), username2);
        assertThat(obfuUsername2).isNotEqualTo(obfuUsername);
        int levenshteinDifference = calculateSimplifiedLevenshteinDifference(obfuUsername, obfuUsername2);
        assertThat(levenshteinDifference).isGreaterThan(8);
    }

    @Test
    public void testObfuscateLastNameTooLong() {
        String lastName = "Mustermann";
        String obfuscatedLastName = ObfuscationStrategies.obfuscateLastName(
                new ObfuscationContext(new ObfuscationMappedValueRegister(), "test", true, "id")
                    .registerCurrentData(Map.of("id", 1))
                    .registerCurrentFieldMapping(new FieldMapping("lastName", ObfuscationType.LAST_NAME).contentGroup("lastNames"))
                    .withMaxLength(new MaxLengthKey.ByContentGroup("lastNames"), 2), lastName);
        assertThat(lastName).isNotEqualTo(obfuscatedLastName);
        assertThat(SyntheticNames.LAST_NAMES).doesNotContain(obfuscatedLastName);
        assertThat(obfuscatedLastName).hasSize(2);
    }

    @Test
    public void testObfuscateCompanyName() {
        String companyName = "TechCorp";
        String obfuscatedCompanyName = ObfuscationStrategies.obfuscateCompanyName(ObfuscationContext.empty(), companyName);
        assertThat(companyName).isNotEqualTo(obfuscatedCompanyName);
        assertThat(obfuscatedCompanyName).doesNotContain(companyName);
    }

    @Test
    public void testObfuscateTelephoneNumber() {
        String telNr = "+43002330302020";
        String obfuTelNr = ObfuscationStrategies.obfuscateTelephoneNumber(ObfuscationContext.empty(), telNr);
        assertThat(obfuTelNr).isNotEqualTo(telNr);
        assertThat(obfuTelNr).doesNotContain(telNr);

        String obfuTelNrAgain = ObfuscationStrategies.obfuscateTelephoneNumber(ObfuscationContext.empty(), telNr);
        assertThat(obfuTelNr).isEqualTo(obfuTelNrAgain);

        String telNr2 = telNr+"1";
        String obfuTelNr2 = ObfuscationStrategies.obfuscateTelephoneNumber(ObfuscationContext.empty(), telNr2);
        assertThat(obfuTelNr2).isNotEqualTo(telNr2);
        int levenshteinDifference = calculateSimplifiedLevenshteinDifference(obfuTelNr, obfuTelNr2);
        assertThat(levenshteinDifference).isGreaterThan(8);
    }

    private int calculateSimplifiedLevenshteinDifference(String str1, String str2) {
        int length = Math.min(str1.length(), str2.length());
        int differenceCount = 0;
        for (int i = 0; i < length; i++) {
            if (str1.charAt(i) != str2.charAt(i)) {
                differenceCount++;
            }
        }
        return differenceCount + Math.abs(str1.length() - str2.length());
    }

    @Test
    public void testObfuscateWithRegex() {
        String input = "email: test@example.com";
        String regex = "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}";

        // Input format for regex replace is "regex::value"
        String obfuscatedInput = ObfuscationStrategies.obfuscateWithRegex(ObfuscationContext.empty(), input, regex);

        // Ensure the email is obfuscated
        assertThat(input).isNotEqualTo(obfuscatedInput);
        assertThat(obfuscatedInput).doesNotContain("test@example.com");

        assertThat(obfuscatedInput).startsWith("email: ");
    }

    @Test
    public void testEnumObfuscation() {
        String email = "user@domain.com";
        String firstName = "Max";
        String lastName = "Müller";
        String companyName = "BigCorp";
        String regexInput = "[a-zA-Z]+::ThisIsMyEmail@example.com";

        ObfuscationContext context = ObfuscationContext.empty();

        assertThat(email).isNotEqualTo(ObfuscationType.EMAIL.obfuscate(context, email));
        assertThat(firstName).isNotEqualTo(ObfuscationType.FIRST_NAME.obfuscate(context, firstName));
        assertThat(lastName).isNotEqualTo(ObfuscationType.LAST_NAME.obfuscate(context, lastName));
        assertThat(companyName).isNotEqualTo(ObfuscationType.COMPANY_NAME.obfuscate(context, companyName));
        assertThat(regexInput).isNotEqualTo(ObfuscationType.REGEX_REPLACE.obfuscate(context, regexInput));
    }

    @Test
    public void testFirstNameDistribution() {
        int sampleSize = 10000;  // Number of random first names to generate
        Map<String, Integer> nameDistribution = new TreeMap<>();
        Random random = new Random();

        for (String name : SyntheticNames.FIRST_NAMES) {
            nameDistribution.put(name, 0);
        }

        for (int i = 0; i < sampleSize; i++) {
            String randomFirstName = generateRandomString(random, 5 + random.nextInt(15));
            String obfuscatedFirstName = ObfuscationStrategies.obfuscateFirstName(ObfuscationContext.empty(), randomFirstName);

            nameDistribution.put(obfuscatedFirstName, nameDistribution.get(obfuscatedFirstName) + 1);
        }

        int expectedAvg = sampleSize / SyntheticNames.FIRST_NAMES.size();
        int lowerToleranceBound = (int) (expectedAvg * 0.1);
        int upperToleranceBound = expectedAvg * 5;

        boolean isDistributionValid = true;
        StringBuilder distributionSummary = new StringBuilder();

        Set<String> unevenStrings = new HashSet<>();

        for (Map.Entry<String, Integer> entry : nameDistribution.entrySet()) {
            int count = entry.getValue();
            distributionSummary.append(entry.getKey()).append(": ").append(count).append("\n");
            // If the distribution is outside the tolerance, mark it invalid
            if (count < lowerToleranceBound || count > upperToleranceBound) {
                isDistributionValid = false;
                unevenStrings.add(entry.getKey());
            }
        }

        if (!isDistributionValid) {
            logger.severe("Uneven strings: "+ unevenStrings);
            logger.severe("Obfuscated Name Distribution:\n" + distributionSummary);
        }

        assertThat(isDistributionValid).withFailMessage("Obfuscated name distribution is too uneven").isTrue();
    }

    private static ObfuscationContext contextOfRow(FieldMapping mapping) {
        return new ObfuscationContext(new ObfuscationMappedValueRegister(), "test", true, "id")
            .registerCurrentData(Map.of("id", 1))
            .registerCurrentFieldMapping(mapping);
    }

    private static FieldMapping fixed(Object replacement) {
        return new FieldMapping("field", ObfuscationType.FIXED).withParam(ObfuParam.fixedReplacement, replacement);
    }

    @Test
    public void email_withoutAtSign_isRejected() {
        assertThatThrownBy(() -> ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), "not an email"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    public void email_withADomainOfLessThanThreeCharacters_hasThreeDomainParts() {
        String email = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), "john@ab");

        assertThat(domainLabelsOf(email)).hasSize(3);
    }

    @Test
    public void emails_ofTheSameDomain_getTheSameDomain() {
        String john = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), "john@northwind-trade.com");
        String mary = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), "mary@northwind-trade.com");

        assertThat(domainLabelsOf(john)).isEqualTo(domainLabelsOf(mary));
    }

    @Test
    public void emails_ofDomainsWithTheSameBeginning_shareNoDomainLabelAtTheBeginning() {
        String trade = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), "john@northwind-trade.com");
        String cargo = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), "john@northwind-cargo.com");

        assertThat(domainLabelsOf(trade).get(0)).isNotEqualTo(domainLabelsOf(cargo).get(0));
        assertThat(domainLabelsOf(trade).get(1)).isNotEqualTo(domainLabelsOf(cargo).get(1));
    }

    @Test
    public void companyNames_withTheSameBeginning_shareNoWordAtTheBeginning() {
        List<String> trade = wordsOf(ObfuscationStrategies.obfuscateCompanyName(ObfuscationContext.empty(), "Northwind Trade AG"));
        List<String> cargo = wordsOf(ObfuscationStrategies.obfuscateCompanyName(ObfuscationContext.empty(), "Northwind Cargo AG"));

        assertThat(trade.get(0)).isNotEqualTo(cargo.get(0));
        assertThat(trade.get(1)).isNotEqualTo(cargo.get(1));
    }

    @Test
    public void streetNames_withTheSameBeginning_startWithAnotherWord() {
        FieldMapping austrianStreet = new FieldMapping("street", ObfuscationType.STREET_NAME).withCountries(Country.AT);
        List<String> allee = wordsOf(ObfuscationStrategies.obfuscateStreetName(contextOfRow(austrianStreet), "Lindenallee"));
        List<String> gasse = wordsOf(ObfuscationStrategies.obfuscateStreetName(contextOfRow(austrianStreet), "Lindengasse"));

        assertThat(allee.get(0)).isNotEqualTo(gasse.get(0));
    }

    private static List<String> domainLabelsOf(String email) {
        return List.of(email.substring(email.indexOf('@') + 1).split("\\."));
    }

    private static List<String> wordsOf(String value) {
        return List.of(value.split(" "));
    }

    @Test
    public void email_withADomainOfThreeCharacters_hasThreeDomainParts() {
        String email = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), "john@a.b");

        assertThat(email.substring(email.indexOf('@') + 1).split("\\.")).hasSize(3);
    }

    @Test
    public void email_withALongerDomain_hasFourDomainParts() {
        String email = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), "john@example.com");

        assertThat(email.substring(email.indexOf('@') + 1).split("\\.")).hasSize(4);
    }

    @Test
    public void email_usesTheSyntheticNamesOfTheSameRow() {
        ObfuscationContext context = contextOfRow(new FieldMapping("email", ObfuscationType.EMAIL));
        String firstName = ObfuscationStrategies.obfuscateFirstName(context, "Maximilian");
        String lastName = ObfuscationStrategies.obfuscateLastName(context, "Mustermann");

        String email = ObfuscationStrategies.obfuscateEmail(context, "office@example.com");

        assertThat(email).startsWith(firstName.toLowerCase() + "." + lastName.toLowerCase() + "@");
    }

    @Test
    public void email_withThreeNameParts_getsNamesFromTheWholeLocalPart() {
        String email = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), "anna.maria.muster@example.com");
        String other = ObfuscationStrategies.obfuscateEmail(ObfuscationContext.empty(), "anna.maria.beispiel@example.com");

        assertThat(email).matches("[a-zäöüß-]+\\.[a-zäöüß-]+@.+").doesNotContain("anna", "maria", "muster");
        assertThat(email).isNotEqualTo(other);
    }

    @Test
    public void shortCompanyName_withoutACompanyNameInTheRow_isACompanyName() {
        ObfuscationContext context = contextOfRow(new FieldMapping("shortName", ObfuscationType.COMPANY_NAME_SHORT));

        String shortName = ObfuscationStrategies.obfuscateShortCompanyName(context, "MMB");

        assertThat(shortName).isEqualTo(
            ObfuscationStrategies.obfuscateCompanyName(ObfuscationContext.empty(), "MMB"));
    }

    @Test
    public void shortCompanyName_afterACompanyNameInTheRow_isMadeOfItsInitials() {
        ObfuscationContext context = contextOfRow(new FieldMapping("shortName", ObfuscationType.COMPANY_NAME_SHORT));
        String companyName = ObfuscationStrategies.obfuscateCompanyName(context, "Mustermann Maschinenbau GmbH");

        String shortName = ObfuscationStrategies.obfuscateShortCompanyName(context, "MMB");

        String initials = Arrays.stream(companyName.split("\\s+")).map(word -> word.substring(0, 1))
            .collect(Collectors.joining());
        assertThat(companyName.length()).isGreaterThan(10);
        assertThat(shortName).isEqualTo(initials);
    }

    @Test
    public void shortCompanyName_isNotLongerThanTheLongestOriginalShortName() {
        ObfuscationContext context = contextOfRow(
            new FieldMapping("shortName", ObfuscationType.COMPANY_NAME_SHORT).contentGroup("shortNames"))
            .withMaxLength(new MaxLengthKey.ByContentGroup("shortNames"), 3);
        ObfuscationStrategies.obfuscateCompanyName(context, "Mustermann Maschinenbau GmbH");

        assertThat(ObfuscationStrategies.obfuscateShortCompanyName(context, "MMB")).hasSize(3);
    }

    @Test
    public void streetNo_keepsTheTypeOfTheOriginal() {
        ObfuscationContext context = ObfuscationContext.empty();

        assertThat(ObfuscationStrategies.obfuscateStreetNo(context, "12a")).asString().matches("\\d{3}");
        assertThat(ObfuscationStrategies.obfuscateStreetNo(context, 12)).isInstanceOf(Integer.class);
        assertThat(ObfuscationStrategies.obfuscateStreetNo(context, 12L)).isInstanceOf(Long.class);
        assertThat(ObfuscationStrategies.obfuscateStreetNo(context, 12.0)).isInstanceOf(Double.class);
        assertThat(ObfuscationStrategies.obfuscateStreetNo(context, new BigDecimal("12.0"))).isInstanceOf(BigDecimal.class);
        assertThat(ObfuscationStrategies.obfuscateStreetNo(context, new BigInteger("12"))).isInstanceOf(BigInteger.class);
        assertThat((Integer) ObfuscationStrategies.obfuscateStreetNo(context, 12)).isBetween(0, 999);
    }

    @Test
    public void streetNo_ofAnUnsupportedType_isRejected() {
        assertThatThrownBy(() -> ObfuscationStrategies.obfuscateStreetNo(ObfuscationContext.empty(), true))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("Boolean");
    }

    @Test
    public void streetNo_isTheSameForTheSameOriginal_andDiffersBetweenOriginals() {
        ObfuscationContext context = ObfuscationContext.empty();
        Set<Object> replacements = new HashSet<>();
        for (int streetNo = 0; streetNo < 50; streetNo++) {
            replacements.add(ObfuscationStrategies.obfuscateStreetNo(context, String.valueOf(streetNo)));
        }

        assertThat(ObfuscationStrategies.obfuscateStreetNo(context, "12"))
            .isEqualTo(ObfuscationStrategies.obfuscateStreetNo(context, "12"));
        assertThat(replacements).hasSizeGreaterThan(40);
    }

    @Test
    public void zipCode_asLong_staysALong() {
        assertThat(ObfuscationStrategies.obfuscateZipCode(ObfuscationContext.empty(), 4020L)).isInstanceOf(Long.class);
    }

    @Test
    public void fixedReplacement_returnsTheConstant() {
        assertThat(ObfuscationStrategies.obfuscateByFixedReplacement(contextOfRow(fixed("REDACTED")), "secret"))
            .isEqualTo("REDACTED");
        assertThat(ObfuscationStrategies.obfuscateByFixedReplacement(contextOfRow(fixed(0)), 5000)).isEqualTo(0);
    }

    @Test
    public void fixedReplacement_returnsTheResultOfAClosureThatGetsTheRowAndTheContext() {
        Closure<Object> closure = new Closure<>(null) {
            @Override
            public Object call(Object... args) {
                Map<?, ?> row = (Map<?, ?>) args[0];
                ObfuscationContext context = (ObfuscationContext) args[1];
                return "row " + row.get("id") + " of " + context.getCurrentFieldMapping().getField();
            }
        };

        assertThat(ObfuscationStrategies.obfuscateByFixedReplacement(contextOfRow(fixed(closure)), "secret"))
            .isEqualTo("row 1 of field");
    }

    @Test
    public void fixedReplacement_ofAnotherTypeThanTheOriginal_isRejected() {
        assertThatThrownBy(() -> ObfuscationStrategies.obfuscateByFixedReplacement(contextOfRow(fixed("text")), 5000))
            .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> ObfuscationStrategies.obfuscateByFixedReplacement(contextOfRow(fixed(0)), "secret"))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    public void fixedReplacement_ofAnotherType_isAcceptedWhenTheTypeCheckIsOff() {
        ObfuscationContext context = new ObfuscationContext(new ObfuscationMappedValueRegister(), "test", false, "id")
            .registerCurrentData(Map.of("id", 1))
            .registerCurrentFieldMapping(fixed(0));

        assertThat(ObfuscationStrategies.obfuscateByFixedReplacement(context, "secret")).isEqualTo(0);
    }

    @Test
    public void fixedReplacement_withoutTheParameter_isRejected() {
        ObfuscationContext context = contextOfRow(new FieldMapping("field", ObfuscationType.FIXED));

        assertThatThrownBy(() -> ObfuscationStrategies.obfuscateByFixedReplacement(context, "secret"))
            .isInstanceOf(NullPointerException.class).hasMessageContaining("fixedReplacement");
    }

    @Test
    public void everyNameBasedType_givesTheSameReplacementForTheSameValue_andAnotherForAnotherSeed() {
        for (ObfuscationType type : List.of(ObfuscationType.FIRST_NAME, ObfuscationType.LAST_NAME,
            ObfuscationType.COMPANY_NAME, ObfuscationType.STREET_NAME, ObfuscationType.USERNAME, ObfuscationType.EMAIL,
            ObfuscationType.TEL_NUMBER)) {
            String original = "maximilian.mustermann@example-company.com";
            ObfuscationContext otherSeed = new ObfuscationContext(new ObfuscationMappedValueRegister(), "other", true, "id")
                .registerCurrentData(Map.of("id", 1))
                .registerCurrentFieldMapping(FieldMapping.NONE_MAPPING);

            Object replacement = type.obfuscate(ObfuscationContext.empty(), original);

            assertThat(replacement).as(type.name()).isEqualTo(type.obfuscate(ObfuscationContext.empty(), original))
                .isNotEqualTo(original)
                .isNotEqualTo(type.obfuscate(otherSeed, original));
        }
    }

    @Test
    public void none_returnsTheValue() {
        assertThat(ObfuscationType.NONE.obfuscate(ObfuscationContext.empty(), "value")).isEqualTo("value");
    }

    private String generateRandomString(Random random, int length) {
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(characters.charAt(random.nextInt(characters.length())));
        }
        return sb.toString();
    }
}
