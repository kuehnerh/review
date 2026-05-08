package it.schwarz.jobs.review.coupon.provider.jpa;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "APPLICATION", indexes = @Index(name = "IDX_APPLICATION_COUPON_CODE", columnList = "COUPON_CODE"))
public class ApplicationJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COUPON_CODE", nullable = false)
    private CouponJpaEntity coupon;

    @Column(name = "TIMESTAMP", nullable = false)
    private Instant timestamp;

    protected ApplicationJpaEntity() {
    }

    public ApplicationJpaEntity(CouponJpaEntity coupon, Instant timestamp) {
        this.coupon = coupon;
        this.timestamp = timestamp;
    }

    public Long getId() {
        return id;
    }

    public String getCouponCode() {
        return coupon.getCode();
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
