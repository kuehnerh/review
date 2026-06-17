package it.schwarz.jobs.review.coupon.domain.entity;

import java.math.BigDecimal;

public class AmountOfMoney {
    public static final AmountOfMoney ZERO = new AmountOfMoney(BigDecimal.ZERO);
    private final BigDecimal amount;

    private AmountOfMoney(BigDecimal amount) {
        this.amount = amount;
    }

    public static AmountOfMoney of(String amountAsString) {
        return new AmountOfMoney(new BigDecimal(amountAsString));
    }

    public static AmountOfMoney of(BigDecimal amountAsBigDecimal) {
        return new AmountOfMoney(amountAsBigDecimal);
    }

    public boolean isGreaterThan(AmountOfMoney otherAmount) {
        return (amount.compareTo(otherAmount.amount) > 0);
    }

    public boolean isLessThan(AmountOfMoney otherAmount) {
        return (amount.compareTo(otherAmount.amount) < 0);
    }

    public AmountOfMoney subtract(AmountOfMoney other) {
        return new AmountOfMoney(this.amount.subtract(other.amount));
    }

    public BigDecimal toBigDecimal() {
        return amount;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof AmountOfMoney other)) return false;
        return amount.compareTo(other.amount) == 0;
    }

    @Override
    public int hashCode() {
        return amount.stripTrailingZeros().hashCode();
    }
}
