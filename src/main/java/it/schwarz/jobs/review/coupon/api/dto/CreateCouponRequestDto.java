package it.schwarz.jobs.review.coupon.api.dto;

import it.schwarz.jobs.review.coupon.domain.entity.AmountOfMoney;
import it.schwarz.jobs.review.coupon.domain.entity.Coupon;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateCouponRequestDto(

        @NotNull
        @Size(min = 3, max = 20)
        @Pattern(regexp = "^[A-Z0-9_]+$")
        String code,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("10000.00")
        BigDecimal discount,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("10000.00")
        BigDecimal minBasketValue,

        @NotNull
        @Size(min = 1, max = 1000)
        String description) {

    public Coupon toCoupon() {
        return new Coupon(
                code,
                AmountOfMoney.of(discount),
                AmountOfMoney.of(minBasketValue),
                description
        );
    }
}
