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
