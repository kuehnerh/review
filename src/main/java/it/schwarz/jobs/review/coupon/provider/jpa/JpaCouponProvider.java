package it.schwarz.jobs.review.coupon.provider.jpa;

import it.schwarz.jobs.review.coupon.domain.entity.AmountOfMoney;
import it.schwarz.jobs.review.coupon.domain.entity.Coupon;
import it.schwarz.jobs.review.coupon.domain.entity.CouponApplications;
import it.schwarz.jobs.review.coupon.domain.usecase.CouponProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class JpaCouponProvider implements CouponProvider {

    private final CouponJpaRepository couponJpaRepository;
    private final ApplicationJpaRepository applicationRepository;

    public JpaCouponProvider(CouponJpaRepository couponJpaRepository, ApplicationJpaRepository applicationRepository) {
        this.couponJpaRepository = couponJpaRepository;
        this.applicationRepository = applicationRepository;
    }

    @Override
    @Transactional
    public Coupon createCoupon(Coupon coupon) {
        try {
            var persisted = couponJpaRepository.saveAndFlush(domainToJpa(coupon));
            return jpaToDomain(persisted);
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalStateException("Coupon already exists: " + coupon.getCode(), ex);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Coupon> findAll() {
        return couponJpaRepository.findAllWithApplicationCount().stream()
                .map(this::projectionToDomain)
                .toList();
    }

    @Override
    @Transactional
    public void registerCouponApplication(String couponCode) {
        applicationRepository.save(new ApplicationJpaEntity(
                couponJpaRepository.getReferenceById(couponCode),
                Instant.now()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Coupon> findById(String couponCode) {
        return couponJpaRepository.findById(couponCode)
                .map(this::jpaToDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CouponApplications> getCouponApplications(String couponCode) {
        return couponJpaRepository.findById(couponCode)
                .map(couponJpaEntity -> new CouponApplications(
                        couponJpaEntity.getCode(),
                        couponJpaEntity.getApplications().stream()
                                .map(ApplicationJpaEntity::getTimestamp)
                                .toList()));
    }

    private CouponJpaEntity domainToJpa(Coupon coupon) {
        return new CouponJpaEntity(
                coupon.getCode(),
                coupon.getDiscount().toBigDecimal(),
                coupon.getDescription(),
                coupon.getMinBasketValue().toBigDecimal()
        );
    }

    private Coupon projectionToDomain(CouponWithApplicationCount projection) {
        return new Coupon(
                projection.getCode(),
                AmountOfMoney.of(projection.getDiscount()),
                AmountOfMoney.of(projection.getMinBasketValue()),
                projection.getDescription(),
                projection.getApplicationCount()
        );
    }

    private Coupon jpaToDomain(CouponJpaEntity couponJpaEntity) {
        return new Coupon(
                couponJpaEntity.getCode(),
                AmountOfMoney.of(couponJpaEntity.getDiscount()),
                AmountOfMoney.of(couponJpaEntity.getMinBasketValue()),
                couponJpaEntity.getDescription(),
                couponJpaEntity.getApplications().size()
        );
    }

}
