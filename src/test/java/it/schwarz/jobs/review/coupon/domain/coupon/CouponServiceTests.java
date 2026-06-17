package it.schwarz.jobs.review.coupon.domain.coupon;

import it.schwarz.jobs.review.coupon.domain.entity.AmountOfMoney;
import it.schwarz.jobs.review.coupon.domain.entity.Basket;
import it.schwarz.jobs.review.coupon.domain.exception.BasketValueTooLowException;
import it.schwarz.jobs.review.coupon.domain.exception.CouponAlreadyExistsException;
import it.schwarz.jobs.review.coupon.domain.exception.CouponCodeNotFoundException;
import it.schwarz.jobs.review.coupon.provider.inmem.InMemoryCouponProvider;
import it.schwarz.jobs.review.coupon.testobjects.TestObjects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CouponServiceTests {

    @Test
    void testFindAllCoupons() {
        var couponService = new CouponService(new InMemoryCouponProvider());
        var allCoupons = couponService.findAllCoupons();
        assertThat(allCoupons).hasSize(3);
    }

    @Test
    void testCreateCoupon() {
        var couponService = new CouponService(new InMemoryCouponProvider());
        var createdCoupon = couponService.createCoupon(TestObjects.coupons().COUPON_12_20());
        assertThat(createdCoupon).isNotNull();
    }

    @Test
    void testCreateCouponDuplicate() {
        var couponService = new CouponService(new InMemoryCouponProvider());
        var coupon = TestObjects.coupons().COUPON_12_20();
        couponService.createCoupon(coupon);
        assertThatThrownBy(() -> couponService.createCoupon(coupon))
                .isInstanceOf(CouponAlreadyExistsException.class)
                .hasMessageContaining("Coupon already exists");
    }

    @Test
    void testApplyCoupon() {
        var couponService = new CouponService(new InMemoryCouponProvider());
        var countBefore = couponService.getApplications("TEST_05_50").applicationTimestamps().size();
        var result = couponService.applyCoupon(new Basket(AmountOfMoney.of("60.00")), "TEST_05_50");
        assertThat(result).isNotNull();
        assertThat(result.discountedBasketValue().toBigDecimal()).isEqualByComparingTo("55.00");
        var applications = couponService.getApplications("TEST_05_50");
        assertThat(applications.applicationTimestamps()).hasSize(countBefore + 1);
    }

    @Test
    void testApplyCouponWithNotExistingCoupon() {
        var couponService = new CouponService(new InMemoryCouponProvider());
        var basket = new Basket(AmountOfMoney.of("60.00"));
        assertThatThrownBy(() -> couponService.applyCoupon(basket, "NON_EXISTING"))
                .isInstanceOf(CouponCodeNotFoundException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"3.00", "10.00"})
    void testApplyCouponWithBasketTooLow(String basketValue) {
        var couponService = new CouponService(new InMemoryCouponProvider());
        var basket = new Basket(AmountOfMoney.of(basketValue));
        assertThatThrownBy(() -> couponService.applyCoupon(basket, "TEST_05_50"))
                .isInstanceOf(BasketValueTooLowException.class);
    }

}
