package it.schwarz.jobs.review.coupon.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import it.schwarz.jobs.review.coupon.domain.coupon.CouponProvider;
import it.schwarz.jobs.review.coupon.provider.inmem.InMemoryCouponProvider;
import jakarta.persistence.EntityManager;
import it.schwarz.jobs.review.coupon.provider.jpa.ApplicationJpaRepository;
import it.schwarz.jobs.review.coupon.provider.jpa.CouponJpaRepository;
import it.schwarz.jobs.review.coupon.provider.jpa.JpaCouponProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CouponAppConfig {

    @Bean
    @ConditionalOnProperty(name = "coupon.provider", havingValue = "jpa", matchIfMissing = true)
    public CouponProvider jpaCouponProvider(
            CouponJpaRepository couponJpaRepository,
            ApplicationJpaRepository applicationRepository,
            EntityManager entityManager) {
        return new JpaCouponProvider(couponJpaRepository, applicationRepository, entityManager);
    }

    @Bean
    @ConditionalOnProperty(name = "coupon.provider", havingValue = "inmem")
    public CouponProvider inMemoryCouponProvider() {
        return new InMemoryCouponProvider();
    }

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Coupon Service API")
                        .version("1.0.0")
                        .description("API for managing and applying discount coupons"));
    }

}
