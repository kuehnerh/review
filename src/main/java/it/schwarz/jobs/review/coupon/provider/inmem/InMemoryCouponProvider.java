package it.schwarz.jobs.review.coupon.provider.inmem;

import it.schwarz.jobs.review.coupon.domain.entity.AmountOfMoney;
import it.schwarz.jobs.review.coupon.domain.entity.Coupon;
import it.schwarz.jobs.review.coupon.domain.entity.CouponApplications;
import it.schwarz.jobs.review.coupon.domain.coupon.CouponProvider;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * InMemory Implementation to simplify local test and development.
 * You can use this if there is no real database available.
 */
public class InMemoryCouponProvider implements CouponProvider {

    private final Map<String, Coupon> coupons = new ConcurrentHashMap<>();
    private final Map<String, CouponApplications> couponApplications = new ConcurrentHashMap<>();

    public InMemoryCouponProvider() {
        List.of(
                new Coupon("TEST_05_50",  AmountOfMoney.of("5.00"),  AmountOfMoney.of("50.00"),  "5 for 50"),
                new Coupon("TEST_15_100", AmountOfMoney.of("15.00"), AmountOfMoney.of("100.00"), "15 for 100"),
                new Coupon("TEST_40_200", AmountOfMoney.of("40.00"), AmountOfMoney.of("200.00"), "40  for 200")
        ).forEach(c -> coupons.put(c.code(), c));

        var now = Instant.now();
        var applicationDateTimes = List.of(
                now.plusSeconds(1),
                now.plusSeconds(2),
                now.plusSeconds(3),
                now.plusSeconds(4)
        );
        couponApplications.put("TEST_05_50", new CouponApplications("TEST_05_50", applicationDateTimes));
    }


    @Override
    public Coupon createCoupon(Coupon coupon) {
        if (coupons.putIfAbsent(coupon.code(), coupon) != null) {
            throw new IllegalStateException("Coupon already exists: " + coupon.code());
        }
        return coupon;
    }

    @Override
    public List<Coupon> findAll() {
        return coupons.values()
                .stream()
                .map(this::withCount)
                .toList();
    }

    @Override
    public Optional<Coupon> findById(String couponCode) {
        return Optional.ofNullable(coupons.get(couponCode)).map(this::withCount);
    }

    @Override
    public void registerCouponApplication(Coupon coupon) {
        couponApplications.compute(coupon.code(), (code, existing) -> {
            List<Instant> updated = new ArrayList<>(existing != null ? existing.applicationTimestamps() : List.of());
            updated.add(Instant.now());
            return new CouponApplications(code, updated);
        });
    }

    @Override
    public Optional<CouponApplications> getCouponApplications(String couponCode) {
        if (!coupons.containsKey(couponCode)) {
            return Optional.empty();
        }
        return Optional.of(couponApplications.getOrDefault(couponCode, new CouponApplications(couponCode, List.of())));
    }

    private Coupon withCount(Coupon coupon) {
        CouponApplications applications = couponApplications.get(coupon.code());
        long count = applications == null ? 0 : applications.applicationTimestamps().size();
        return new Coupon(coupon.code(), coupon.discount(), coupon.minBasketValue(), coupon.description(), count);
    }
}
