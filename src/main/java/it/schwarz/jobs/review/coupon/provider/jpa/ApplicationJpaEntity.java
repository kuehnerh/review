package it.schwarz.jobs.review.coupon.provider.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "APPLICATION")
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

    public ApplicationJpaEntity() {
    }

    public ApplicationJpaEntity(CouponJpaEntity coupon, Instant timestamp) {
        this.coupon = coupon;
        this.timestamp = timestamp;
    }

    public Long getId() {
        return id;
    }

    public CouponJpaEntity getCoupon() {
        return coupon;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
