package io.github.mmarinschek.obfuscation.api;

import groovy.lang.Closure;
import io.github.mmarinschek.obfuscation.api.MultiFileObfuscator.FileToObfuscate;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class RegexReplaceObfuscationTest {

    private static FieldMapping remark(String regex) {
        return new FieldMapping("remark", ObfuscationType.REGEX_REPLACE).withRegex(regex);
    }

    private static List<Object> obfuscate(FieldMapping mapping, Object... remarks) {
        List<Map<String, Object>> rows = List.of(remarks).stream()
            .map(remark -> Map.of("remark", remark))
            .collect(Collectors.toList());
        FileContent result = new MultiFileObfuscator().obfuscateAll(List.of(new FileToObfuscate(
            new ObfuscationConfig("orders.json", List.of(mapping)), new FileContent("orders.json", rows))))
            .get("orders.json");
        return result.getContent().stream().map(row -> row.get("remark")).collect(Collectors.toList());
    }

    private static String obfuscateOne(FieldMapping mapping, String remark) {
        return obfuscate(mapping, remark).get(0).toString();
    }

    @Test
    public void theMatch_isReplacedCharacterByCharacter_andTheRestStays() {
        String replacement = obfuscateOne(remark("\\d{4,}"), "Invoice for ACME, ref 4711");

        assertThat(replacement).matches("Invoice for ACME, ref \\d{4}").isNotEqualTo("Invoice for ACME, ref 4711");
    }

    @Test
    public void digitsUpperCaseAndLowerCaseLetters_areReplacedByTheirKind_otherCharactersStay() {
        String replacement = obfuscateOne(remark("[A-Za-z]{2}-[\\w.]+/\\d+"), "see Kd-ab.CD_9/0042 today");

        assertThat(replacement).matches("see [A-Z][a-z]-[a-z]{2}\\.[A-Z]{2}_\\d/\\d{4} today");
        assertThat(replacement).doesNotContain("Kd-ab.CD_9/0042");
    }

    @Test
    public void everyMatchOfAValue_isReplaced() {
        String replacement = obfuscateOne(remark("\\d{4}"), "4711 and 4712, then 4713");

        assertThat(replacement).matches("\\d{4} and \\d{4}, then \\d{4}").doesNotContain("4711", "4712", "4713");
    }

    @Test
    public void withGroups_onlyTheTextOfTheGroupsIsReplaced() {
        String replacement = obfuscateOne(remark("ref (\\d+) of customer (\\d+)"), "ref 4711 of customer 990017, 12 items");

        assertThat(replacement).matches("ref \\d{4} of customer \\d{6}, 12 items").doesNotContain("4711", "990017");
    }

    @Test
    public void aGroupThatDidNotTakePartInTheMatch_isSkipped() {
        String replacement = obfuscateOne(remark("ref (\\d+)|customer (\\d+)"), "customer 990017");

        assertThat(replacement).matches("customer \\d{6}").doesNotContain("990017");
    }

    @Test
    public void nestedGroups_areReplacedOnce() {
        String replacement = obfuscateOne(remark("((\\d{2})-(\\d{2}))"), "code 47-11 end");

        assertThat(replacement).matches("code \\d{2}-\\d{2} end").doesNotContain("47-11");
    }

    @Test
    public void theSameText_getsTheSameReplacement_inEveryValue() {
        List<Object> replacements = obfuscate(remark("\\d{6}"), "customer 990017 called", "call back 990017", "customer 990018");

        String first = replacements.get(0).toString().replaceAll("\\D", "");
        assertThat(replacements.get(1).toString()).isEqualTo("call back " + first);
        assertThat(replacements.get(2).toString()).isNotEqualTo("customer " + first);
    }

    @Test
    public void aValueWithoutAMatch_staysAsItIs_whenAnotherValueOfTheFileMatches() {
        assertThat(obfuscate(remark("\\d{4,}"), "no number here", "ref 4711").get(0)).isEqualTo("no number here");
    }

    @Test
    public void anExpressionThatMatchesNoValueOfTheFile_isRejected() {
        assertThatThrownBy(() -> obfuscate(remark("\\d{4,}"), "no number here", "ref 12"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("remark")
            .hasMessageContaining("orders.json")
            .hasMessageContaining("mayMatchNoRow");
    }

    @Test
    public void anExpressionThatMatchesNoValue_isAccepted_whenTheMappingAllowsIt() {
        assertThat(obfuscate(remark("\\d{4,}").mayMatchNoRow(), "no number here")).containsExactly("no number here");
    }

    private static final String CONTACT = "customer (\\S+), contact (\\w+) (\\w+), salary (\\d+)";

    private static FieldMapping contactRemark() {
        return remark(CONTACT)
            .group(1, new FieldMapping("customerNo", ObfuscationType.PATTERN).withPattern("KD-######"))
            .group(2, ObfuscationType.FIRST_NAME)
            .group(3, new FieldMapping("lastName", ObfuscationType.LAST_NAME))
            .group(4, new FieldMapping("salary", ObfuscationType.NUMBER).within(0, 30000, 60000, 100000));
    }

    private static List<Map<String, Object>> obfuscateRows(List<FieldMapping> mappings, List<Map<String, Object>> rows) {
        return new MultiFileObfuscator().obfuscateAll(List.of(new FileToObfuscate(
            new ObfuscationConfig("orders.json", mappings), new FileContent("orders.json", rows))))
            .get("orders.json").getContent();
    }

    @Test
    public void aGroupWithAType_isReplacedLikeAFieldOfThatType() {
        String replacement = obfuscateOne(contactRemark(), "note: customer KD-000017, contact Maximilian Mustermann, salary 43500.");

        Matcher parts = Pattern.compile("note: customer (KD-\\d{6}), contact (\\w+) (\\w+), salary (\\d{5})\\.").matcher(replacement);
        assertThat(parts.matches()).as(replacement).isTrue();
        assertThat(parts.group(1)).isNotEqualTo("KD-000017");
        assertThat(SyntheticNames.FIRST_NAMES).contains(parts.group(2));
        assertThat(SyntheticNames.LAST_NAMES).contains(parts.group(3));
        assertThat(Integer.parseInt(parts.group(4))).isBetween(30000, 59999);
        assertThat(replacement).doesNotContain("Maximilian", "Mustermann", "43500");
    }

    @Test
    public void aGroupWithTheFieldMappingOfAColumn_getsTheReplacementOfThatColumn() {
        List<Map<String, Object>> rows = obfuscateRows(
            List.of(
                new FieldMapping("lastName", ObfuscationType.LAST_NAME),
                new FieldMapping("customerNo", ObfuscationType.PATTERN).withPattern("KD-######"),
                new FieldMapping("salary", ObfuscationType.NUMBER).within(0, 30000, 60000, 100000),
                contactRemark()),
            List.of(
                Map.of("lastName", "Mustermann", "customerNo", "KD-000017", "salary", 43500,
                    "remark", "customer KD-000017, contact Maximilian Mustermann, salary 43500"),
                Map.of("lastName", "Li", "customerNo", "KD-000018", "salary", 9000,
                    "remark", "nothing to replace here")));

        Map<String, Object> row = rows.get(0);
        assertThat(row.get("lastName")).isNotEqualTo("Mustermann");
        assertThat(row.get("remark").toString())
            .startsWith("customer " + row.get("customerNo") + ", contact ")
            .endsWith(" " + row.get("lastName") + ", salary " + row.get("salary"));
        assertThat(rows.get(1).get("remark")).isEqualTo("nothing to replace here");
    }

    @Test
    public void aNameInAGroup_isNotLongerThanTheLongestOriginalOfThatGroup() {
        FieldMapping mapping = remark("contact (\\w+)").group(1, ObfuscationType.LAST_NAME);
        String[] remarks = IntStream.range(0, 60).mapToObj(i -> "contact L" + (char) ('a' + i % 26) + (i % 2 == 0 ? "x" : "xy"))
            .toArray(String[]::new);

        assertThat(obfuscate(mapping, (Object[]) remarks))
            .allSatisfy(remark -> assertThat(remark.toString()).matches("contact \\S{1,4}"));
    }

    @Test
    public void aGroupWithoutAType_isReplacedCharacterByCharacter_nextToGroupsWithAType() {
        String replacement = obfuscateOne(remark("ref (\\d+) for (\\w+)").group(2, ObfuscationType.LAST_NAME), "ref 4711 for Mustermann");

        assertThat(replacement).matches("ref \\d{4} for \\w+").doesNotContain("4711", "Mustermann");
    }

    @Test
    public void aGroupOfTypeNone_staysAsItIs() {
        String replacement = obfuscateOne(remark("(\\w+) ref (\\d+)").group(1, ObfuscationType.NONE), "ACME ref 4711");

        assertThat(replacement).matches("ACME ref \\d{4}").isNotEqualTo("ACME ref 4711");
    }

    @Test
    public void aGroupWithAType_insideAnotherGroup_isRejected() {
        FieldMapping mapping = remark("(ref (\\d+))").group(2, ObfuscationType.NUMBER);

        assertThatThrownBy(() -> obfuscate(mapping, "ref 4711"))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("remark").hasMessageContaining("(?:");
    }

    @Test
    public void group_rejectsNumbersThatTheExpressionDoesNotHave_andUnsuitableMappings() {
        assertThatThrownBy(() -> remark("(\\d+)").group(2, ObfuscationType.NUMBER))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("2");
        assertThatThrownBy(() -> remark("(\\d+)").group(0, ObfuscationType.NUMBER))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> remark("(\\d+)").group(1, ObfuscationType.REGEX_REPLACE))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("REGEX_REPLACE");
        assertThatThrownBy(() -> new FieldMapping("remark", ObfuscationType.REGEX_REPLACE).group(1, ObfuscationType.NUMBER))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("withRegex");
        assertThatThrownBy(() -> new FieldMapping("lastName", ObfuscationType.LAST_NAME).group(1, ObfuscationType.NUMBER))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("REGEX_REPLACE");
    }

    @Test
    public void anEmptyGroup_isSkipped() {
        String replacement = obfuscateOne(remark("ref (\\d*)x").group(1, ObfuscationType.NUMBER), "ref x and ref 12x");

        assertThat(replacement).matches("ref x and ref \\d{2}x").isNotEqualTo("ref x and ref 12x");
    }

    @Test
    public void twoGroupsWithATypeThatOverlap_areRejected() {
        FieldMapping mapping = remark("((\\d+))").group(1, ObfuscationType.NUMBER).group(2, ObfuscationType.NUMBER);

        assertThatThrownBy(() -> obfuscate(mapping, "ref 4711"))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("remark").hasMessageContaining("(?:")
            .hasMessageNotContaining("4711");
    }

    @Test
    public void aLetterOutsideAToZ_staysAsItIs() {
        assertThat(obfuscateOne(remark("K\\S+"), "see Kä-1 today")).matches("see [A-Z]ä-\\d today");
    }

    @Test
    public void aGroupWithAFixedReplacement_getsThatText() {
        FieldMapping fixed = new FieldMapping("remark#1", ObfuscationType.FIXED).withParam(ObfuParam.fixedReplacement, "XXX");

        assertThat(obfuscateOne(remark("for (\\w+)").group(1, fixed), "ref for Mustermann.")).isEqualTo("ref for XXX.");
    }

    @Test
    public void aGroupWithoutReplacement_isRejected() {
        Closure<Object> noReplacement = new Closure<>(null) {
            @Override
            public Object call(Object... args) {
                return null;
            }
        };
        FieldMapping fixed = new FieldMapping("remark#1", ObfuscationType.FIXED).withParam(ObfuParam.fixedReplacement, noReplacement);

        assertThatThrownBy(() -> obfuscate(remark("for (\\w+)").group(1, fixed), "ref for Mustermann"))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("remark").hasMessageNotContaining("Mustermann");
    }

    @Test
    public void aGroupWithALetterPattern_andACountrySpecificGroup_areReplaced() {
        FieldMapping mapping = remark("code (\\w+) in (\\w+)")
            .group(1, new FieldMapping("code", ObfuscationType.PATTERN).withPattern("???"))
            .group(2, ObfuscationType.CITY_NAME);

        String replacement = obfuscateOne(mapping, "code ABC in Klagenfurt, done");

        assertThat(replacement).matches("code [A-Z]{3} in \\S.*, done").doesNotContain("Klagenfurt");
    }

    @Test
    public void aGroupWithATypeThatDidNotTakePartInTheMatch_isSkipped() {
        FieldMapping mapping = remark("ref (\\d+)|customer (\\d+)").group(2, ObfuscationType.NUMBER);

        assertThat(obfuscate(mapping, "ref 12", "customer 990017"))
            .satisfiesExactly(
                first -> assertThat(first.toString()).matches("ref \\d{2}"),
                second -> assertThat(second.toString()).matches("customer [1-9]\\d{5}").isNotEqualTo("customer 990017"));
    }

    @Test
    public void aNameInAGroup_doesNotChangeTheNamesOfTheRowThatTheEmailUses() {
        List<FieldMapping> mappings = List.of(
            new FieldMapping("firstName", ObfuscationType.FIRST_NAME),
            new FieldMapping("lastName", ObfuscationType.LAST_NAME),
            remark("contact (\\w+) (\\w+)").group(1, ObfuscationType.FIRST_NAME).group(2, ObfuscationType.LAST_NAME),
            new FieldMapping("email", ObfuscationType.EMAIL));
        Map<String, Object> row = obfuscateRows(mappings, List.of(Map.of("id", 1, "firstName", "Maximilian",
            "lastName", "Mustermann", "remark", "contact Erika Musterfrau",
            "email", "maximilian.mustermann@a-very-long-domain-of-the-company.example"))).get(0);

        assertThat(row.get("email").toString())
            .startsWith((row.get("firstName") + "." + row.get("lastName") + "@").toLowerCase());
        assertThat(row.get("remark").toString())
            .isNotEqualTo("contact " + row.get("firstName") + " " + row.get("lastName"))
            .doesNotContain("Erika", "Musterfrau");
    }

    @Test
    public void anEmailInAGroup_isReplacedWithoutTheNamesOfTheRow() {
        List<FieldMapping> mappings = List.of(
            new FieldMapping("firstName", ObfuscationType.FIRST_NAME),
            new FieldMapping("lastName", ObfuscationType.LAST_NAME),
            remark("mail (\\S+@\\S+)").group(1, ObfuscationType.EMAIL));
        Map<String, Object> row = obfuscateRows(mappings, List.of(Map.of("id", 1, "firstName", "Maximilian",
            "lastName", "Mustermann", "remark", "mail erika.musterfrau@a-very-long-domain.example"))).get(0);

        assertThat(row.get("remark").toString()).matches("mail \\S+\\.\\S+@\\S+")
            .doesNotContain("erika", "musterfrau")
            .doesNotStartWith(("mail " + row.get("firstName") + "." + row.get("lastName") + "@").toLowerCase());
    }

    @Test
    public void aGroupWithTheFieldMappingOfAColumn_getsTheReplacementOfThatColumn_inAnotherFile() {
        List<String> lastNames = List.of("Mustermann", "Li", "Oberhuber-Schmidinger");
        List<Map<String, Object>> persons = lastNames.stream().map(name -> Map.<String, Object>of("lastName", name))
            .collect(Collectors.toList());
        List<Map<String, Object>> notes = lastNames.stream().map(name -> Map.<String, Object>of("remark", "call " + name + " back"))
            .collect(Collectors.toList());
        FieldMapping lastName = new FieldMapping("lastName", ObfuscationType.LAST_NAME);

        Map<String, FileContent> result = new MultiFileObfuscator().obfuscateAll(List.of(
            new FileToObfuscate(new ObfuscationConfig("notes.json", List.of(
                remark("call (\\S+) back").group(1, new FieldMapping("lastName", ObfuscationType.LAST_NAME)))),
                new FileContent("notes.json", notes)),
            new FileToObfuscate(new ObfuscationConfig("persons.json", List.of(lastName)), new FileContent("persons.json", persons))));

        for (int i = 0; i < lastNames.size(); i++) {
            Object replacedName = result.get("persons.json").getContent().get(i).get("lastName");
            assertThat(replacedName).isNotEqualTo(lastNames.get(i));
            assertThat(result.get("notes.json").getContent().get(i).get("remark")).isEqualTo("call " + replacedName + " back");
        }
    }

    @Test
    public void group_rejectsAFieldMappingWithACondition() {
        Closure<Boolean> always = new Closure<>(null) {
            @Override
            public Boolean call(Object... args) {
                return true;
            }
        };

        assertThatThrownBy(() -> remark("(\\d+)").group(1, new FieldMapping("salary", ObfuscationType.NUMBER).setApplyIf(always)))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("condition");
    }

    @Test
    public void aValueThatIsNotText_isRejected() {
        assertThatThrownBy(() -> obfuscate(remark("\\d+"), 4711))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("remark");
    }

    @Test
    public void theTypeWithoutAnExpression_isRejected() {
        assertThatThrownBy(() -> obfuscate(new FieldMapping("remark", ObfuscationType.REGEX_REPLACE), "ref 4711"))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("remark").hasMessageContaining("withRegex");
    }

    @Test
    public void withRegex_rejectsAnInvalidExpression_andOtherTypes() {
        assertThatThrownBy(() -> remark("(\\d+")).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("remark");
        assertThatThrownBy(() -> new FieldMapping("lastName", ObfuscationType.LAST_NAME).withRegex("\\d+"))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("REGEX_REPLACE");
    }
}
