package it.schwarz.jobs.review.coupon.domain.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class AmountOfMoneyTests {

    @Test
    void testZero() {
        assertThat(AmountOfMoney.ZERO.toBigDecimal()).isZero();
    }

    @ParameterizedTest
    @CsvSource({
            "1.22, true",
            "1.00, true",
            "0,    true",
            "-1.23, true",
            "1.23, false",
            "1.3,  false"
    })
    void testIsGreaterThan(String other, boolean expected) {
        var amount = AmountOfMoney.of("1.23");
        assertThat(amount.isGreaterThan(AmountOfMoney.of(other))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "1.22, false",
            "1.00, false",
            "0,    false",
            "-1.23, false",
            "1.23, false",
            "1.3,  true"
    })
    void testIsLessThan(String other, boolean expected) {
        var amount = AmountOfMoney.of("1.23");
        assertThat(amount.isLessThan(AmountOfMoney.of(other))).isEqualTo(expected);
    }

    @Test
    void testComparisonWithNull() {
        var amount = AmountOfMoney.of("1.23");
        assertThatNullPointerException().isThrownBy(
                () -> amount.isGreaterThan(null)
        );
    }

    @Test
    void testCreationWithNull() {
        assertThatNullPointerException().isThrownBy(
                () -> AmountOfMoney.of((String) null)
        );
    }

    @Test
    void testSubtract() {
        var result = AmountOfMoney.of("5.00").subtract(AmountOfMoney.of("2.00"));
        assertThat(result.toBigDecimal()).isEqualByComparingTo("3.00");
    }
}
