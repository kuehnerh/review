package it.schwarz.jobs.review.coupon.domain.entity;

public record ApplicationResult(Basket basket, Coupon appliedCoupon) {

    public AmountOfMoney discountedBasketValue() {
        return basket.value().subtract(appliedCoupon.discount());
    }
}
