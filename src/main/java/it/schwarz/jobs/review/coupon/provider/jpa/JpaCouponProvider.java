package it.schwarz.jobs.review.coupon.provider.jpa;

import it.schwarz.jobs.review.coupon.domain.entity.AmountOfMoney;
import it.schwarz.jobs.review.coupon.domain.entity.Coupon;
import it.schwarz.jobs.review.coupon.domain.entity.CouponApplications;
import it.schwarz.jobs.review.coupon.domain.coupon.CouponProvider;
import jakarta.persistence.EntityManager;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class JpaCouponProvider implements CouponProvider {

    private final CouponJpaRepository couponJpaRepository;
    private final ApplicationJpaRepository applicationRepository;
    private final EntityManager entityManager;

    public JpaCouponProvider(CouponJpaRepository couponJpaRepository, ApplicationJpaRepository applicationRepository, EntityManager entityManager) {
        this.couponJpaRepository = couponJpaRepository;
        this.applicationRepository = applicationRepository;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public Coupon createCoupon(Coupon coupon) {
        try {
            var entity = domainToJpa(coupon);
            entityManager.persist(entity);
            entityManager.flush();
            return jpaToDomain(entity);
        } catch (ConstraintViolationException ex) {
            throw new IllegalStateException("Coupon already exists: " + coupon.code(), ex);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Coupon> findAll() {
        return couponJpaRepository.findAllWithApplicationCount().stream()
                .map(this::toCoupon)
                .toList();
    }

    @Override
    @Transactional
    public void registerCouponApplication(Coupon coupon) {
        var couponEntity = couponJpaRepository.getReferenceById(coupon.code());
        applicationRepository.save(new ApplicationJpaEntity(couponEntity, Instant.now()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Coupon> findById(String couponCode) {
        return couponJpaRepository.findById(couponCode).map(this::jpaToDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CouponApplications> getCouponApplications(String couponCode) {
        return couponJpaRepository.findById(couponCode).map(entity -> {
            var timestamps = entity.getApplications().stream()
                    .map(ApplicationJpaEntity::getTimestamp)
                    .toList();
            return new CouponApplications(couponCode, timestamps);
        });
    }

    private CouponJpaEntity domainToJpa(Coupon coupon) {
        return new CouponJpaEntity(
                coupon.code(),
                coupon.discount().toBigDecimal(),
                coupon.minBasketValue().toBigDecimal(),
                coupon.description()
        );
    }

    private Coupon jpaToDomain(CouponJpaEntity couponJpaEntity) {
        return new Coupon(
                couponJpaEntity.getCode(),
                AmountOfMoney.of(couponJpaEntity.getDiscount()),
                AmountOfMoney.of(couponJpaEntity.getMinBasketValue()),
                couponJpaEntity.getDescription(),
                0L
        );
    }

    private Coupon toCoupon(CouponWithApplicationCount couponWithCount) {
        return new Coupon(
                couponWithCount.getCode(),
                AmountOfMoney.of(couponWithCount.getDiscount()),
                AmountOfMoney.of(couponWithCount.getMinBasketValue()),
                couponWithCount.getDescription(),
                couponWithCount.getApplicationCount()
        );
    }

}
