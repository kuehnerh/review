package it.schwarz.jobs.review.coupon.domain.coupon;

import it.schwarz.jobs.review.coupon.domain.entity.ApplicationResult;
import it.schwarz.jobs.review.coupon.domain.entity.Basket;
import it.schwarz.jobs.review.coupon.domain.entity.Coupon;
import it.schwarz.jobs.review.coupon.domain.entity.CouponApplications;
import it.schwarz.jobs.review.coupon.domain.exception.BasketValueTooLowException;
import it.schwarz.jobs.review.coupon.domain.exception.CouponAlreadyExistsException;
import it.schwarz.jobs.review.coupon.domain.exception.CouponCodeNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.MessageFormat;
import java.util.List;

@Service
public class CouponService {

    private static final Logger log = LoggerFactory.getLogger(CouponService.class);

    private final CouponProvider couponProvider;

    public CouponService(CouponProvider couponProvider) {
        this.couponProvider = couponProvider;
    }

    public Coupon createCoupon(Coupon coupon) {
        try {
            Coupon created = couponProvider.createCoupon(coupon);
            log.info("Coupon created: {}", created.code());
            return created;
        } catch (IllegalStateException ex) {
            throw new CouponAlreadyExistsException("Coupon already exists: " + coupon.code());
        }
    }

    public List<Coupon> findAllCoupons() {
        return couponProvider.findAll();
    }

    public CouponApplications getApplications(String couponCode) {
        var foundCouponApplications = couponProvider.getCouponApplications(couponCode);
        if (foundCouponApplications.isEmpty()) {
            throw new CouponCodeNotFoundException(MessageFormat.format("Coupon-Code {0} not found.", couponCode));
        }
        return foundCouponApplications.get();
    }

    @Transactional
    public ApplicationResult applyCoupon(Basket basket, String couponCode) {

        var basketValue = basket.value();
        var foundCoupon = couponProvider.findById(couponCode);

        if (foundCoupon.isEmpty()) {
            throw new CouponCodeNotFoundException(MessageFormat.format("Coupon-Code {0} not found.", couponCode));
        }

        var couponToApply = foundCoupon.get();
        if (basketValue.isLessThan(couponToApply.discount())) {
            throw new BasketValueTooLowException(MessageFormat.format(
                    "The basket value ({0}) must not be less than the discount ({1}).",
                    basketValue.toBigDecimal(), couponToApply.discount().toBigDecimal()));
        }

        if (basketValue.isLessThan(couponToApply.minBasketValue())) {
            throw new BasketValueTooLowException(MessageFormat.format(
                    "The basket value ({0}) must not be less than the min. allowed basket value ({1}).",
                    basketValue.toBigDecimal(), couponToApply.minBasketValue().toBigDecimal()));
        }

        couponProvider.registerCouponApplication(couponToApply);
        log.info("Coupon applied: {} to basket value {}", couponToApply.code(), basketValue.toBigDecimal());

        return new ApplicationResult(basket, couponToApply);
    }

}
