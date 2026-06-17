package it.schwarz.jobs.review.coupon.api.dto;

import it.schwarz.jobs.review.coupon.domain.entity.Coupon;

import java.math.BigDecimal;

public record CouponDto(
        String code,
        BigDecimal discount,
        BigDecimal minBasketValue,
        String description,
        long applicationCount) {

    public static CouponDto of(Coupon coupon) {
        return new CouponDto(
                coupon.code(),
                coupon.discount().toBigDecimal(),
                coupon.minBasketValue().toBigDecimal(),
                coupon.description(),
                coupon.applicationCount());
    }
}
