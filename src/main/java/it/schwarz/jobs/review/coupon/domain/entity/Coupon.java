package it.schwarz.jobs.review.coupon.domain.entity;

public record Coupon(String code, AmountOfMoney discount, AmountOfMoney minBasketValue, String description, long applicationCount) {

    public Coupon(String code, AmountOfMoney discount, AmountOfMoney minBasketValue, String description) {
        this(code, discount, minBasketValue, description, 0);
    }
}
