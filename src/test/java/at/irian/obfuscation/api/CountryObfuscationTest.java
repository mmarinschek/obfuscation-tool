package at.irian.obfuscation.api;

import at.irian.obfuscation.ObfuscationTool;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class CountryObfuscationTest {

    private static ObfuscationContext contextFor(ObfuscationType type, Country... countries) {
        return ObfuscationContext.empty()
            .registerCurrentFieldMapping(new FieldMapping("field", type).withCountries(countries));
    }

    private static Country countryOfPhoneNumber(String phoneNumber) {
        return Country.ALL.stream()
            .filter(country -> phoneNumber.startsWith("+" + country.getCallingCode()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("no known calling code in " + phoneNumber));
    }

    private static Country countryOfCity(String city) {
        return Country.ALL.stream()
            .filter(country -> country.getCities().contains(city))
            .findFirst()
            .orElseThrow(() -> new AssertionError("no country has the city " + city));
    }

    @Test
    public void allCountriesAreTheEuMemberStatesAndSwitzerland() {
        assertThat(Country.ALL).hasSize(28).contains(Country.CH, Country.AT, Country.FR, Country.PL);
    }

    @Test
    public void everyCountryHasCompleteData() {
        assertThat(Country.ALL).allSatisfy(country -> {
            assertThat(country.getCallingCode()).containsOnlyDigits();
            assertThat(country.getCities()).hasSizeGreaterThanOrEqualTo(10).doesNotHaveDuplicates();
            assertThat(country.getStreetWords()).isNotEmpty().doesNotHaveDuplicates();
            assertThat(country.getZipPattern()).contains("#");
        });
    }

    @Test
    public void telephoneNumber_restrictedToOneCountry_startsWithItsCallingCode() {
        String french = ObfuscationStrategies.obfuscateTelephoneNumber(
            contextFor(ObfuscationType.TEL_NUMBER, Country.FR), "+43650123456789");
        String swiss = ObfuscationStrategies.obfuscateTelephoneNumber(
            contextFor(ObfuscationType.TEL_NUMBER, Country.CH), "+43650123456789");

        assertThat(french).startsWith("+33").hasSize(16);
        assertThat(french.substring(1)).containsOnlyDigits();
        assertThat(swiss).startsWith("+41").hasSize(16);
    }

    @Test
    public void telephoneNumber_withoutRestriction_usesSeveralCountries() {
        Set<Country> countries = IntStream.range(0, 200)
            .mapToObj(i -> ObfuscationStrategies.obfuscateTelephoneNumber(ObfuscationContext.empty(), "+4365012345" + i))
            .map(CountryObfuscationTest::countryOfPhoneNumber)
            .collect(Collectors.toSet());

        assertThat(countries).hasSizeGreaterThan(10);
    }

    @Test
    public void telephoneNumber_restrictedToSeveralCountries_usesOnlyThose() {
        Set<Country> countries = IntStream.range(0, 100)
            .mapToObj(i -> ObfuscationStrategies.obfuscateTelephoneNumber(
                contextFor(ObfuscationType.TEL_NUMBER, Country.DE, Country.CH, Country.AT), "+4365012345" + i))
            .map(CountryObfuscationTest::countryOfPhoneNumber)
            .collect(Collectors.toSet());

        assertThat(countries).containsExactlyInAnyOrder(Country.DE, Country.CH, Country.AT);
    }

    @Test
    public void countrySelection_doesNotDependOnTheOrderOfTheConfiguredCountries() {
        String first = ObfuscationStrategies.obfuscateTelephoneNumber(
            contextFor(ObfuscationType.TEL_NUMBER, Country.AT, Country.DE, Country.CH), "+43650123456789");
        String second = ObfuscationStrategies.obfuscateTelephoneNumber(
            contextFor(ObfuscationType.TEL_NUMBER, Country.CH, Country.AT, Country.DE), "+43650123456789");

        assertThat(first).isEqualTo(second);
    }

    @Test
    public void cityName_restrictedToOneCountry_isACityOfThatCountry() {
        String city = ObfuscationStrategies.obfuscateCityName(contextFor(ObfuscationType.CITY_NAME, Country.SE), "Linz");

        assertThat(Country.SE.getCities()).contains(city);
    }

    @Test
    public void cityName_withoutRestriction_usesSeveralCountries() {
        Set<Country> countries = IntStream.range(0, 200)
            .mapToObj(i -> ObfuscationStrategies.obfuscateCityName(ObfuscationContext.empty(), "City" + i))
            .map(CountryObfuscationTest::countryOfCity)
            .collect(Collectors.toSet());

        assertThat(countries).hasSizeGreaterThan(10);
    }

    @Test
    public void zipCode_asString_followsTheFormatOfTheCountry() {
        assertThat(ObfuscationStrategies.obfuscateZipCode(contextFor(ObfuscationType.ZIP_CODE, Country.PL), "4020"))
            .asString().matches("\\d{2}-\\d{3}");
        assertThat(ObfuscationStrategies.obfuscateZipCode(contextFor(ObfuscationType.ZIP_CODE, Country.NL), "4020"))
            .asString().matches("\\d{4} [A-Z]{2}");
        assertThat(ObfuscationStrategies.obfuscateZipCode(contextFor(ObfuscationType.ZIP_CODE, Country.CH), "4020"))
            .asString().matches("\\d{4}");
    }

    @Test
    public void zipCode_asNumber_staysANumberWithTheDigitCountOfTheCountry() {
        Object zipCode = ObfuscationStrategies.obfuscateZipCode(contextFor(ObfuscationType.ZIP_CODE, Country.PL), 4020);

        assertThat(zipCode).isInstanceOf(Integer.class);
        assertThat((Integer) zipCode).isBetween(0, 99999);
    }

    @Test
    public void streetName_putsTheStreetWordWhereTheCountryPutsIt() {
        String french = ObfuscationStrategies.obfuscateStreetName(
            contextFor(ObfuscationType.STREET_NAME, Country.FR), "Landstraße");
        String german = ObfuscationStrategies.obfuscateStreetName(
            contextFor(ObfuscationType.STREET_NAME, Country.DE), "Landstraße");

        assertThat(Country.FR.getStreetWords()).anySatisfy(word -> assertThat(french).startsWith(word + " "));
        assertThat(Country.DE.getStreetWords()).anySatisfy(word -> assertThat(german).endsWith(" " + word));
    }

    private static String zipRegexOf(Country country) {
        return country.getZipPattern().chars()
            .mapToObj(c -> c == '#' ? "\\d" : c == '?' ? "[A-Z]" : java.util.regex.Pattern.quote(String.valueOf((char) c)))
            .collect(Collectors.joining());
    }

    private static Map<String, Object> address(int id, String city, String zip, String street, String phone, String country) {
        Map<String, Object> address = new LinkedHashMap<>();
        address.put("id", id);
        address.put("city", city);
        address.put("zip", zip);
        address.put("street", street);
        address.put("phone", phone);
        address.put("country", country);
        return address;
    }

    private static ObfuscationConfig addressConfig(String fileName) {
        return new ObfuscationConfig(fileName)
            .obfuscate("city", ObfuscationType.CITY_NAME)
            .obfuscate("zip", ObfuscationType.ZIP_CODE)
            .obfuscate("street", ObfuscationType.STREET_NAME)
            .obfuscate("phone", ObfuscationType.TEL_NUMBER)
            .obfuscate("country", ObfuscationType.COUNTRY_CODE);
    }

    private static ObfuscationConfig addressConfigWithCountryFromCity(String fileName) {
        return addressConfig(fileName).countryFrom("city");
    }

    @Test
    public void noCityBelongsToTwoCountries() {
        List<String> allCities = Country.ALL.stream()
            .flatMap(country -> country.getCities().stream())
            .collect(Collectors.toList());

        assertThat(allCities).doesNotHaveDuplicates();
    }

    @Test
    public void allAddressFieldsOfARow_getTheSameCountry() {
        List<Map<String, Object>> addresses = IntStream.range(0, 100)
            .mapToObj(i -> address(i, "Original City Name Number " + i, "A-1234-" + (100 + i),
                "Original Street Name Number " + i, "+436501234567" + (100 + i), "AT"))
            .collect(Collectors.toList());

        ObfuscationResult result = new ObfuscationTool(
            new ObfuscationConfigs("seed").addFileConfig(addressConfig("addresses.json")))
            .obfuscateInMemory(Map.of("addresses.json", new FileContent("addresses.json", addresses)));

        FileContent obfuscated = result.getObfuscatedFileContents().get("addresses.json");
        Set<Country> countries = IntStream.range(0, 100).mapToObj(row -> {
            Country country = countryOfCity(obfuscated.getFieldValueOfRow(row, "city").toString());
            String street = obfuscated.getFieldValueOfRow(row, "street").toString();

            assertThat(obfuscated.getFieldValueOfRow(row, "country")).isEqualTo(country.name());
            assertThat(countryOfPhoneNumber(obfuscated.getFieldValueOfRow(row, "phone").toString())).isEqualTo(country);
            assertThat(obfuscated.getFieldValueOfRow(row, "zip")).asString().matches(zipRegexOf(country));
            assertThat(country.getStreetWords()).anySatisfy(word ->
                assertThat(street.startsWith(word + " ") || street.endsWith(" " + word)).isTrue());
            return country;
        }).collect(Collectors.toSet());

        assertThat(countries).hasSizeGreaterThan(10);
    }

    @Test
    public void countryFrom_givesTheSameCityTheSameCountryInEveryFile() {
        ObfuscationConfigs configs = new ObfuscationConfigs("seed")
            .addFileConfig(addressConfigWithCountryFromCity("customers.json"))
            .addFileConfig(addressConfigWithCountryFromCity("suppliers.json"));

        Map<String, FileContent> files = new LinkedHashMap<>();
        files.put("customers.json", new FileContent("customers.json", List.of(
            address(1, "Original City Name", "A-1234-100", "First Street Name", "+43650123456700", "AT"))));
        files.put("suppliers.json", new FileContent("suppliers.json", List.of(
            address(7, "Original City Name", "A-9876-200", "Other Street Name", "+43650123456799", "AT"))));

        ObfuscationResult result = new ObfuscationTool(configs).obfuscateInMemory(files);

        FileContent customers = result.getObfuscatedFileContents().get("customers.json");
        FileContent suppliers = result.getObfuscatedFileContents().get("suppliers.json");
        assertThat(suppliers.getFieldValueOfRow(0, "city")).isEqualTo(customers.getFieldValueOfRow(0, "city"));
        assertThat(suppliers.getFieldValueOfRow(0, "country")).isEqualTo(customers.getFieldValueOfRow(0, "country"));
        assertThat(countryOfPhoneNumber(suppliers.getFieldValueOfRow(0, "phone").toString()))
            .isEqualTo(countryOfPhoneNumber(customers.getFieldValueOfRow(0, "phone").toString()));
    }

    @Test
    public void countryFrom_withoutAValueInTheReferencedField_stillGivesTheRowOneCountry() {
        ObfuscationResult result = new ObfuscationTool(
            new ObfuscationConfigs("seed").addFileConfig(addressConfigWithCountryFromCity("addresses.json")))
            .obfuscateInMemory(Map.of("addresses.json", new FileContent("addresses.json", List.of(
                address(1, null, "A-1234-100", "Original Street Name", "+43650123456700", "AT")))));

        FileContent obfuscated = result.getObfuscatedFileContents().get("addresses.json");
        Country country = Country.valueOf(obfuscated.getFieldValueOfRow(0, "country").toString());
        assertThat(obfuscated.getFieldValueOfRow(0, "city")).isNull();
        assertThat(countryOfPhoneNumber(obfuscated.getFieldValueOfRow(0, "phone").toString())).isEqualTo(country);
        assertThat(obfuscated.getFieldValueOfRow(0, "zip")).asString().matches(zipRegexOf(country));
    }

    @Test
    public void aFileWithOneCountrySpecificField_getsTheSameReplacementAsTheStrategyAlone() {
        ObfuscationResult result = new ObfuscationTool(new ObfuscationConfigs("seed")
            .addFileConfig(new ObfuscationConfig("contacts.json").obfuscate("phone", ObfuscationType.TEL_NUMBER)))
            .obfuscateInMemory(Map.of("contacts.json", new FileContent("contacts.json", List.of(
                Map.of("id", 1, "phone", "+43650123456700")))));

        String phoneOfStrategyAlone = ObfuscationStrategies.obfuscateTelephoneNumber(
            new ObfuscationContext(new ObfuscationMappedValueRegister(), "seed", true, "id")
                .registerCurrentFieldMapping(new FieldMapping("phone", ObfuscationType.TEL_NUMBER))
                .registerCurrentData(Map.of("id", 1)),
            "+43650123456700");

        String phoneInFile = result.getObfuscatedFileContents().get("contacts.json").getFieldValueOfRow(0, "phone").toString();
        assertThat(phoneInFile).hasSize("+43650123456700".length());
        assertThat(phoneOfStrategyAlone).startsWith(phoneInFile);
    }

    @Test
    public void withCountries_withoutACountry_isRejected() {
        assertThatThrownBy(() -> new FieldMapping("phone", ObfuscationType.TEL_NUMBER).withCountries())
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ObfuscationConfigs("seed").withCountries())
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    public void countriesOfTheConfiguration_applyToAllFields_andAFieldCanOverrideThem() {
        ObfuscationConfigs configs = new ObfuscationConfigs("seed")
            .withCountries(Country.IT)
            .addFileConfig(new ObfuscationConfig("persons.json")
                .obfuscate("phone", ObfuscationType.TEL_NUMBER)
                .obfuscate("city", ObfuscationType.CITY_NAME)
                .obfuscate(new FieldMapping("fax", ObfuscationType.TEL_NUMBER).withCountries(Country.CH)));

        Map<String, Object> person = new LinkedHashMap<>();
        person.put("id", 1);
        person.put("phone", "+43650123456789");
        person.put("city", "Klagenfurt am Wörthersee");
        person.put("fax", "+43650123456780");

        ObfuscationResult result = new ObfuscationTool(configs)
            .obfuscateInMemory(Map.of("persons.json", new FileContent("persons.json", List.of(person))));

        FileContent obfuscated = result.getObfuscatedFileContents().get("persons.json");
        assertThat(obfuscated.getFieldValueOfRow(0, "phone")).asString().startsWith("+39");
        assertThat(Country.IT.getCities()).contains(obfuscated.getFieldValueOfRow(0, "city").toString());
        assertThat(obfuscated.getFieldValueOfRow(0, "fax")).asString().startsWith("+41");
    }
}
