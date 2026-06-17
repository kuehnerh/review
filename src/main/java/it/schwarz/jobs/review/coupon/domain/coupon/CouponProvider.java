package it.schwarz.jobs.review.coupon.domain.coupon;

import it.schwarz.jobs.review.coupon.domain.entity.Coupon;
import it.schwarz.jobs.review.coupon.domain.entity.CouponApplications;

import java.util.List;
import java.util.Optional;

public interface CouponProvider {
    Coupon createCoupon(Coupon coupon);

    List<Coupon> findAll();

    Optional<Coupon> findById(String couponCode);

    void registerCouponApplication(Coupon coupon);

    Optional<CouponApplications> getCouponApplications(String couponCode);
}
