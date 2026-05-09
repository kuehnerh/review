package it.schwarz.jobs.review.coupon.config;

import it.schwarz.jobs.review.coupon.domain.usecase.CouponProvider;
import it.schwarz.jobs.review.coupon.domain.usecase.CouponUseCases;
import it.schwarz.jobs.review.coupon.provider.inmem.InMemoryCouponProvider;
import it.schwarz.jobs.review.coupon.provider.jpa.ApplicationJpaRepository;
import it.schwarz.jobs.review.coupon.provider.jpa.CouponJpaRepository;
import it.schwarz.jobs.review.coupon.provider.jpa.JpaCouponProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class CouponAppConfig {

    @Bean
    @Profile("prod")
    public CouponProvider jpaCouponProvider(
            CouponJpaRepository couponJpaRepository,
            ApplicationJpaRepository applicationRepository) {
        return new JpaCouponProvider(couponJpaRepository, applicationRepository);
    }

    @Bean
    @Profile({"dev", "default"})
    public CouponProvider inMemoryCouponProvider() {
        return new InMemoryCouponProvider();
    }

    @Bean
    public CouponUseCases couponUseCases(CouponProvider couponProvider) {
        return new CouponUseCases(couponProvider);
    }
}
