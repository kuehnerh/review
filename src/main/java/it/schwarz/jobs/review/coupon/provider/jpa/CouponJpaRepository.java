package it.schwarz.jobs.review.coupon.provider.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CouponJpaRepository extends JpaRepository<CouponJpaEntity, String> {

    /**
     * Find all coupons with the application count.
     * @return List of CouponWithApplicationCount.
     */
    @Query("SELECT c.code AS code, " +
            "c.discount AS discount, " +
            "c.minBasketValue AS minBasketValue, " +
            "c.description AS description, " +
            "COUNT(a) AS applicationCount " +
            "FROM CouponJpaEntity c LEFT JOIN c.applications a " +
            "GROUP BY c.code, c.discount, c.minBasketValue, c.description")
    List<CouponWithApplicationCount> findAllWithApplicationCount();

}
