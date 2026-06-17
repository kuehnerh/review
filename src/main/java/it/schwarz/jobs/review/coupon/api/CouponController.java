package it.schwarz.jobs.review.coupon.api;

import it.schwarz.jobs.review.coupon.api.dto.ApplyCouponRequestDto;
import it.schwarz.jobs.review.coupon.api.dto.ApplyCouponResponseDto;
import it.schwarz.jobs.review.coupon.api.dto.CreateCouponRequestDto;
import it.schwarz.jobs.review.coupon.api.dto.CreateCouponResponseDto;
import it.schwarz.jobs.review.coupon.api.dto.GetCouponApplicationsResponseDto;
import it.schwarz.jobs.review.coupon.api.dto.GetCouponsResponseDto;
import it.schwarz.jobs.review.coupon.domain.coupon.CouponService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coupons")
@Validated
public class CouponController {

    private final CouponService couponService;


    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }


    @GetMapping()
    public ResponseEntity<GetCouponsResponseDto> getCoupons() {
        var coupons = couponService.findAllCoupons();

        // Map from Domain to API
        var response = GetCouponsResponseDto.of(coupons);

        return ResponseEntity.ok(response);
    }


    @PostMapping()
    public ResponseEntity<CreateCouponResponseDto> createCoupon(@Valid @RequestBody CreateCouponRequestDto request) {

        // Map from API to Domain
        var coupon = request.toCoupon();

        var couponCreated = couponService.createCoupon(coupon);

        // Map from Domain to API and return
        var response = CreateCouponResponseDto.of(couponCreated);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{couponCode}/applications")
    public ResponseEntity<GetCouponApplicationsResponseDto> getCouponApplications(
            @PathVariable @Size(min = 1, max = 20) String couponCode) {
        var couponApplications = couponService.getApplications(couponCode);

        // Map from Domain to API
        var response = GetCouponApplicationsResponseDto.of(couponApplications);

        return ResponseEntity.ok(response);
    }


    @PostMapping("/applications")
    public ResponseEntity<ApplyCouponResponseDto> applyCoupon(@Valid @RequestBody ApplyCouponRequestDto request) {

        // Map from API to Domain
        var basket = request.basket().toBasket();
        var couponCode = request.couponCode();

        var applicationResult = couponService.applyCoupon(basket, couponCode);

        // Map from Domain to API and return
        var response = ApplyCouponResponseDto.of(applicationResult);
        return ResponseEntity.ok(response);
    }

}
