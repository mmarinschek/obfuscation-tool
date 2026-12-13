package io.github.mmarinschek.obfuscation.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class NumberAndPatternObfuscationTest {

    private static FieldMapping number() {
        return new FieldMapping("salary", ObfuscationType.NUMBER);
    }

    private static FieldMapping salaryBrackets() {
        return number().within(0, 30000, 60000, 100000);
    }

    private static FieldMapping pattern(String pattern) {
        return new FieldMapping("customerNo", ObfuscationType.PATTERN).withPattern(pattern);
    }

    private static Object obfuscate(FieldMapping mapping, Object original) {
        return obfuscate(mapping, original, "test");
    }

    private static Object obfuscate(FieldMapping mapping, Object original, String seed) {
        ObfuscationContext context = new ObfuscationContext(new ObfuscationMappedValueRegister(), seed, true, "id")
            .registerCurrentData(Map.of("id", 1))
            .registerCurrentFieldMapping(mapping);
        return mapping.getObfuscationType().obfuscate(context, original);
    }

    @ParameterizedTest
    @ValueSource(strings = {"7", "43500", "43500.50", "0.50", "-120", "-0.125", "12345678901234567890", "1234567.000"})
    public void number_asText_keepsDigitCountDecimalsAndSign(String original) {
        String replacement = (String) obfuscate(number(), original);

        assertThat(replacement).hasSameSizeAs(original);
        assertThat(replacement.startsWith("-")).isEqualTo(original.startsWith("-"));
        assertThat(replacement.indexOf('.')).isEqualTo(original.indexOf('.'));
        assertThat(new BigDecimal(replacement).precision()).isEqualTo(new BigDecimal(original).precision());
    }

    @Test
    public void number_keepsTheKindOfTheOriginal() {
        assertThat(obfuscate(number(), 43500)).isInstanceOf(Integer.class);
        assertThat(obfuscate(number(), 43500L)).isInstanceOf(Integer.class);
        assertThat(obfuscate(number(), 4350000000L)).isInstanceOf(Long.class);
        assertThat(obfuscate(number(), new BigInteger("12345678901234567890"))).isInstanceOf(BigInteger.class);
        assertThat(obfuscate(number(), new BigDecimal("43500.50"))).isInstanceOf(BigDecimal.class);
        assertThat(obfuscate(number(), 43500.5)).isInstanceOf(Double.class);
        assertThat(obfuscate(number(), 43500.5f)).isInstanceOf(Double.class);
        assertThat(obfuscate(number(), "43500")).isInstanceOf(String.class);
    }

    @Test
    public void number_withTenDigits_isNotLimitedToTheRangeOfAnInteger() {
        Set<Object> replacements = new HashSet<>();
        for (int original = 2_000_000_000; original < 2_000_000_050; original++) {
            Object replacement = obfuscate(number(), original);
            assertThat(replacement.toString()).matches("[1-9]\\d{9}");
            replacements.add(replacement);
        }
        assertThat(replacements).anySatisfy(replacement -> assertThat(replacement).isInstanceOf(Long.class));
    }

    @Test
    public void number_isTheSameForTheSameOriginal_andAnotherForAnotherOriginalOrSeed() {
        Set<Object> replacements = new HashSet<>();
        for (int original = 40000; original < 40100; original++) {
            replacements.add(obfuscate(number(), original));
        }

        assertThat(replacements).hasSizeGreaterThan(95);
        assertThat(obfuscate(number(), 43500)).isEqualTo(obfuscate(number(), 43500));
        assertThat(obfuscate(number(), 43500)).isNotEqualTo(obfuscate(number(), 43500, "other"));
    }

    @Test
    public void number_asTextAndAsDecimal_getTheSameReplacement() {
        Object fromText = obfuscate(salaryBrackets(), "43500.50");
        Object fromDecimal = obfuscate(salaryBrackets(), new BigDecimal("43500.50"));

        assertThat(fromText).isEqualTo(((BigDecimal) fromDecimal).toPlainString());
    }

    @Test
    public void number_within_staysInTheBracketOfTheOriginal() {
        int changed = 0;
        for (int original = 0; original <= 100000; original += 499) {
            int replacement = (Integer) obfuscate(salaryBrackets(), original);

            assertThat(bracketOf(replacement)).as("original %s, replacement %s", original, replacement)
                .isEqualTo(bracketOf(original));
            changed += replacement == original ? 0 : 1;
        }
        assertThat(changed).isGreaterThan(190);
    }

    private static int bracketOf(int salary) {
        return salary < 30000 ? 0 : salary < 60000 ? 1 : 2;
    }

    @Test
    public void number_within_usesTheWholeBracket() {
        Set<Integer> thousands = new HashSet<>();
        for (int original = 30000; original < 31000; original++) {
            thousands.add((Integer) obfuscate(salaryBrackets(), original) / 1000);
        }

        assertThat(thousands).hasSize(30).allSatisfy(thousand -> assertThat(thousand).isBetween(30, 59));
    }

    @Test
    public void number_within_keepsTheDecimalsOfTheOriginal() {
        String replacement = (String) obfuscate(salaryBrackets(), "43500.50");

        assertThat(replacement).matches("\\d{5}\\.\\d{2}");
        assertThat(new BigDecimal(replacement)).isBetween(new BigDecimal("30000"), new BigDecimal("59999.99"));
    }

    @Test
    public void number_within_includesTheLowestAndTheHighestBound() {
        assertThat((Integer) obfuscate(salaryBrackets(), 0)).isBetween(0, 29999);
        assertThat((Integer) obfuscate(salaryBrackets(), 100000)).isBetween(60000, 100000);
        assertThat((Integer) obfuscate(salaryBrackets(), 60000)).isBetween(60000, 100000);
    }

    @Test
    public void number_within_acceptsNegativeAndDecimalBounds() {
        FieldMapping balance = new FieldMapping("balance", ObfuscationType.NUMBER).within(-1000, 0, new BigDecimal("0.5"), 1000);

        assertThat(new BigDecimal((String) obfuscate(balance, "-250.00"))).isBetween(new BigDecimal("-1000"), new BigDecimal("-0.01"));
        assertThat(new BigDecimal((String) obfuscate(balance, "0.25"))).isBetween(new BigDecimal("0.00"), new BigDecimal("0.49"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "100000.01", "700000"})
    public void number_outsideTheBounds_isRejected_withoutTheValueInTheMessage(String original) {
        assertThatThrownBy(() -> obfuscate(salaryBrackets(), original))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("salary")
            .hasMessageContaining("[0, 30000, 60000, 100000]")
            .satisfies(e -> assertThat(e.getMessage()).doesNotContain(original));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "12a", " ", "1,5", "0x10"})
    public void number_ofTextThatIsNoNumber_isRejected_withoutTheValueInTheMessage(String original) {
        assertThatThrownBy(() -> obfuscate(number(), original))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("salary")
            .satisfies(e -> assertThat(e.getMessage()).doesNotContain("'" + original + "'"));
    }

    @Test
    public void number_ofAnUnsupportedType_isRejected() {
        assertThatThrownBy(() -> obfuscate(number(), true)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    public void within_needsAtLeastTwoAscendingBounds() {
        assertThatThrownBy(() -> number().within(5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> number().within(10, 5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> number().within(1, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> number().within()).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    public void within_isOnlyAllowedForNumbers() {
        assertThatThrownBy(() -> new FieldMapping("lastName", ObfuscationType.LAST_NAME).within(0, 10))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("NUMBER");
    }

    @Test
    public void pattern_replacesDigitAndLetterPlaceholders_andKeepsTheOtherCharacters() {
        assertThat(obfuscate(pattern("KD-######-??"), "KD-123456-AB")).asString().matches("KD-\\d{6}-[A-Z]{2}");
        assertThat(obfuscate(pattern("## ?? ##"), "any")).asString().matches("\\d{2} [A-Z]{2} \\d{2}");
    }

    @Test
    public void pattern_isTheSameForTheSameOriginal_andAnotherForAnotherOriginalOrSeed() {
        Set<Object> replacements = new HashSet<>();
        for (int original = 0; original < 100; original++) {
            replacements.add(obfuscate(pattern("KD-######"), "KD-" + original));
        }

        assertThat(replacements).hasSizeGreaterThan(95);
        assertThat(obfuscate(pattern("KD-######"), "KD-1")).isEqualTo(obfuscate(pattern("KD-######"), "KD-1"));
        assertThat(obfuscate(pattern("KD-######"), "KD-1")).isNotEqualTo(obfuscate(pattern("KD-######"), "KD-1", "other"));
    }

    @Test
    public void pattern_ofDigitsOnly_keepsANumberANumber() {
        assertThat(obfuscate(pattern("######"), 123456)).isInstanceOf(Integer.class);
        assertThat(obfuscate(pattern("######"), "123456")).asString().matches("\\d{6}");
    }

    @Test
    public void pattern_withOtherCharacters_isRejectedForANumber() {
        assertThatThrownBy(() -> obfuscate(pattern("KD-###"), 123))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("customerNo");
    }

    @Test
    public void patternType_withoutAPattern_isRejected() {
        assertThatThrownBy(() -> obfuscate(new FieldMapping("customerNo", ObfuscationType.PATTERN), "KD-1"))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("customerNo").hasMessageContaining("withPattern");
    }

    @Test
    public void withPattern_needsAPlaceholder_andIsOnlyAllowedForThePatternType() {
        assertThatThrownBy(() -> pattern("KD-")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> pattern("")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FieldMapping("lastName", ObfuscationType.LAST_NAME).withPattern("###"))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("PATTERN");
    }
}
