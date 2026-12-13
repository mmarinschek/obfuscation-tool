package io.github.mmarinschek.obfuscation.api;

import io.github.mmarinschek.obfuscation.api.MultiFileObfuscator.FileToObfuscate;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
