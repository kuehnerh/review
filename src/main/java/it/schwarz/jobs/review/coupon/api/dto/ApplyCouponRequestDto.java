package it.schwarz.jobs.review.coupon.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ApplyCouponRequestDto(
        @Valid
        @NotNull
        BasketDto basket,

        @NotBlank
        @Size(min = 3, max = 20)
        @Pattern(regexp = "^[A-Z0-9_]+$")
        String couponCode
) {
}
