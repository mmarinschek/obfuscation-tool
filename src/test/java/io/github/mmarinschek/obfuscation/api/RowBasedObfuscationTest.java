package io.github.mmarinschek.obfuscation.api;

import io.github.mmarinschek.obfuscation.api.MultiFileObfuscator.FileToObfuscate;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class RowBasedObfuscationTest {

    private static List<Map<String, Object>> obfuscate(List<FieldMapping> mappings, List<Map<String, Object>> rows) {
        return new MultiFileObfuscator().obfuscateAll(List.of(new FileToObfuscate(
            new ObfuscationConfig("rows.json", mappings), new FileContent("rows.json", rows))))
            .get("rows.json").getContent();
    }

    private static final List<FieldMapping> COMPANY_AND_SHORT_NAME = List.of(
        new FieldMapping("company", ObfuscationType.COMPANY_NAME),
        new FieldMapping("shortName", ObfuscationType.COMPANY_NAME_SHORT));

    @Test
    public void theShortNameOfACompanyOfTheSameRow_consistsOfTheInitialsOfTheReplacedCompanyName() {
        List<Map<String, Object>> rows = IntStream.range(0, 80)
            .mapToObj(i -> Map.<String, Object>of("id", i, "company", String.format("Company number %04d of the group", i),
                "shortName", String.format("Short %04d", i)))
            .collect(Collectors.toList());

        assertThat(obfuscate(COMPANY_AND_SHORT_NAME, rows)).allSatisfy(row -> {
            String[] words = row.get("company").toString().split("\\s+");
            String firstInitials = Arrays.stream(words).limit(2).map(word -> word.substring(0, 1)).collect(Collectors.joining());
            assertThat(row.get("shortName").toString()).hasSizeBetween(3, 4).startsWith(firstInitials).doesNotContain(" ", "&");
        });
    }

    @Test
    public void theShortName_isBuiltFromTheCompanyNameAsItIsWritten_alsoWhenThatNameIsCut() {
        List<Map<String, Object>> rows = IntStream.range(0, 80)
            .mapToObj(i -> Map.<String, Object>of("id", i, "company", String.format("Company %04d", i),
                "shortName", String.format("Short %04d", i)))
            .collect(Collectors.toList());

        List<Map<String, Object>> result = obfuscate(COMPANY_AND_SHORT_NAME, rows);

        assertThat(result).allSatisfy(row -> {
            String company = row.get("company").toString();
            String[] words = company.split("\\s+");
            String initials = Arrays.stream(words).map(word -> word.substring(0, 1)).collect(Collectors.joining());
            assertThat(company).hasSize(12);
            assertThat(row.get("shortName")).isEqualTo(words.length > 2 ? initials : company.substring(0, 10));
        });
        assertThat(result).extracting(row -> row.get("shortName").toString().length()).contains(3, 10);
    }

    private static Object shortNameFor(String registeredCompanyName) {
        ObfuscationContext context = ObfuscationContext.empty()
            .register(ObfuParam.ObfuscatedCompanyName.toString(), 1, registeredCompanyName);
        return ObfuscationType.COMPANY_NAME_SHORT.obfuscate(context, "original short name");
    }

    @Test
    public void theShortNameOfARegisteredCompanyName_isTheNameItself_itsInitials_orItsFirstTenCharacters() {
        assertThat(shortNameFor("Acme AG")).isEqualTo("Acme AG");
        assertThat(shortNameFor("Mustermann Holding International")).isEqualTo("MHI");
        assertThat(shortNameFor("Mustermann Holding")).isEqualTo("Mustermann");
        assertThat(shortNameFor("Helena Leonard Virtual GmbH & Co. KG")).isEqualTo("HLVG");
    }

    @Test
    public void theShortNameInARowWithoutRegisteredCompanyName_isReplacedLikeACompanyName() {
        Map<String, Object> row = obfuscate(List.of(new FieldMapping("shortName", ObfuscationType.COMPANY_NAME_SHORT)),
            List.of(Map.of("id", 1, "shortName", "ACME"))).get(0);

        assertThat(row.get("shortName").toString()).hasSize(4).isNotEqualTo("ACME");
    }

    @Test
    public void anEmail_inARowWithOnlyTheFirstNameAsColumn_takesBothNamesFromTheAddress() {
        Map<String, Object> row = obfuscate(
            List.of(new FieldMapping("firstName", ObfuscationType.FIRST_NAME), new FieldMapping("email", ObfuscationType.EMAIL)),
            List.of(Map.of("id", 1, "firstName", "Maximilian",
                "email", "maximilian.mustermann@a-very-long-domain-of-the-company.example"))).get(0);

        assertThat(row.get("email").toString())
            .startsWith(row.get("firstName").toString().toLowerCase() + ".")
            .matches("[^.@]+\\.[^.@]+@.+")
            .doesNotContain("mustermann", "maximilian");
    }

    @Test
    public void anEmailWithAnEmptyFirstPartBeforeTheDot_isReplaced() {
        Map<String, Object> row = obfuscate(List.of(new FieldMapping("email", ObfuscationType.EMAIL)),
            List.of(Map.of("email", ".mustermann@a-very-long-domain-of-the-company.example"))).get(0);

        assertThat(row.get("email").toString()).matches("[^.@]+\\.[^.@]+@.+").doesNotContain("mustermann");
    }

    @Test
    public void theDomainOfAnEmail_consistsOfLowerCaseLettersDigitsAndDots() {
        List<Map<String, Object>> rows = IntStream.range(0, 60)
            .mapToObj(i -> Map.<String, Object>of("email", "person" + i + "@domain-number-" + i + "-of-the-company.example"))
            .collect(Collectors.toList());

        assertThat(obfuscate(List.of(new FieldMapping("email", ObfuscationType.EMAIL)), rows))
            .allSatisfy(row -> assertThat(row.get("email").toString()).matches("[^@]+@[a-z0-9.]+"));
    }

    @Test
    public void theContext_givesTheRegisteredValueOfTheCurrentRow_andRejectsARowWithoutId() {
        ObfuscationContext context = ObfuscationContext.empty().register("names", 1, "Li");

        assertThat(context.getCurrentIdValue()).isEqualTo(1);
        assertThat(context.getCurrentRegisteredValue("names")).isEqualTo("Li");
        assertThat(context.findCurrentRegisteredValue("other")).isEmpty();

        context.registerCurrentData(Map.of());
        assertThat(context.findCurrentRegisteredValue("names")).isEmpty();
        assertThatThrownBy(context::getCurrentIdValue).isInstanceOf(NullPointerException.class).hasMessageContaining("id");
    }

    @Test
    public void aContextWithoutCountries_isRejected() {
        assertThatThrownBy(() -> new ObfuscationContext(new ObfuscationMappedValueRegister(), "seed", true, "id",
            new SharedObfuscationState(), List.of()))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("country");
    }

    @Test
    public void maxLengthKeys_areEqualForTheSameNameOfTheSameKind() {
        assertThat(MaxLengthKey.forFieldName("name")).isEqualTo(MaxLengthKey.forFieldName("name"))
            .hasSameHashCodeAs(MaxLengthKey.forFieldName("name"))
            .isNotEqualTo(MaxLengthKey.forFieldName("other"))
            .isNotEqualTo(MaxLengthKey.forContentGroup("name"))
            .isNotEqualTo(null)
            .hasToString("MaxLengthKey.ByFieldName[name]");
        assertThat(MaxLengthKey.forContentGroup("names")).isEqualTo(MaxLengthKey.forContentGroup("names"))
            .hasSameHashCodeAs(MaxLengthKey.forContentGroup("names"))
            .isNotEqualTo(MaxLengthKey.forContentGroup("other"))
            .isNotEqualTo(MaxLengthKey.forFieldName("names"))
            .isNotEqualTo(null)
            .hasToString("MaxLengthKey.ByContentGroup[names]");
    }

    @Test
    public void configs_fromAListOfFileConfigs_giveTheConfigAndTheFieldMappingsOfAFile() {
        FieldMapping lastName = new FieldMapping("lastName", ObfuscationType.LAST_NAME);
        ObfuscationConfig persons = new ObfuscationConfig("persons.json", List.of(lastName));

        ObfuscationConfigs configs = new ObfuscationConfigs("seed", List.of(persons));

        assertThat(configs.getConfigForFile("persons.json")).isSameAs(persons);
        assertThat(persons.getFieldMapping("lastName")).containsExactly(lastName);
        assertThat(persons.getFieldMapping("firstName")).containsExactly(FieldMapping.NONE_MAPPING);
        assertThat(persons.toString()).contains("persons.json");
    }
}
