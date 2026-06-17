package it.schwarz.jobs.review.coupon.testobjects;

import it.schwarz.jobs.review.coupon.api.dto.ApplyCouponRequestDto;
import it.schwarz.jobs.review.coupon.api.dto.BasketDto;
import it.schwarz.jobs.review.coupon.api.dto.CreateCouponRequestDto;

import java.math.BigDecimal;

public class TestRequests {

    public CreateCouponRequestDto validCoupon() {
        return new CreateCouponRequestDto("CODE_12_20", new BigDecimal("12.00"), new BigDecimal("20.00"), "12 for 20");
    }

    public CreateCouponRequestDto invalidCouponOfNegativeDiscount() {
        return new CreateCouponRequestDto("CODE_12_20", new BigDecimal("-12.00"), new BigDecimal("20.00"), "12 for 20");
    }

    public ApplyCouponRequestDto validApplication() {
        return new ApplyCouponRequestDto(new BasketDto(new BigDecimal("60.00")), "TEST_05_50");
    }

    public ApplyCouponRequestDto invalidApplicationOfNotExistingCode() {
        return new ApplyCouponRequestDto(new BasketDto(new BigDecimal("60.00")), "NON_EXISTING_CODE");
    }

    public ApplyCouponRequestDto invalidApplicationWithBasketTooLow() {
        return new ApplyCouponRequestDto(new BasketDto(new BigDecimal("10.00")), "TEST_05_50");
    }
}
