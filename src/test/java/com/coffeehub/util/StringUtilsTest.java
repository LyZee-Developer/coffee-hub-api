package com.coffeehub.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class StringUtilsTest {

    private static final char ESCAPE = '!';

    @Test
    void strip_removesSurroundingWhitespaceAndKeepsNull() {
        assertThat(StringUtils.strip("  dara@example.com\t")).isEqualTo("dara@example.com");
        assertThat(StringUtils.strip("   ")).isEmpty();
        assertThat(StringUtils.strip(null)).isNull();
    }

    @Test
    void stripToNull_turnsBlankIntoNull() {
        assertThat(StringUtils.stripToNull(" +855 12 345 678 ")).isEqualTo("+855 12 345 678");
        assertThat(StringUtils.stripToNull("   ")).isNull();
        assertThat(StringUtils.stripToNull("")).isNull();
        assertThat(StringUtils.stripToNull(null)).isNull();
    }

    @Test
    void escapeLike_escapesWildcardsAndTheEscapeCharacter() {
        assertThat(StringUtils.escapeLike("a_b%c!d", ESCAPE)).isEqualTo("a!_b!%c!!d");
        assertThat(StringUtils.escapeLike("plain", ESCAPE)).isEqualTo("plain");
        assertThat(StringUtils.escapeLike("\\", ESCAPE)).isEqualTo("\\");
    }
}
