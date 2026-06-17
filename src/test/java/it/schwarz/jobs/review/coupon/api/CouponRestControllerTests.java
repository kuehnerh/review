package it.schwarz.jobs.review.coupon.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.schwarz.jobs.review.coupon.api.dto.CreateCouponRequestDto;
import it.schwarz.jobs.review.coupon.domain.entity.ApplicationResult;
import it.schwarz.jobs.review.coupon.domain.entity.Basket;
import it.schwarz.jobs.review.coupon.domain.entity.CouponApplications;
import it.schwarz.jobs.review.coupon.domain.exception.CouponCodeNotFoundException;
import it.schwarz.jobs.review.coupon.domain.coupon.CouponService;
import it.schwarz.jobs.review.coupon.testobjects.TestObjects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CouponController.class)
class CouponRestControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CouponService couponService;


    @Test
    void testGetCoupons() throws Exception {
        when(couponService.findAllCoupons()).thenReturn(new ArrayList<>());

        this.mockMvc
                .perform(get("/api/coupons"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("coupons")));
    }

    @Test
    void testCreateValidCoupon() throws Exception {

        CreateCouponRequestDto request = TestObjects.requests().validCoupon();
        when(couponService.createCoupon(any())).thenReturn(TestObjects.coupons().COUPON_12_20());

        this.mockMvc
                .perform(post("/api/coupons")
                        .content(objectMapper.writeValueAsString(request))
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                )
                .andDo(print())
                .andExpect(status().isCreated())
                .andReturn();
    }

    @ParameterizedTest
    @MethodSource("invalidCouponRequests")
    void testCreateInvalidCoupon(CreateCouponRequestDto request) throws Exception {
        this.mockMvc
                .perform(post("/api/coupons")
                        .content(objectMapper.writeValueAsString(request))
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                )
                .andDo(print())
                .andExpect(status().isBadRequest());
    }

    static Stream<CreateCouponRequestDto> invalidCouponRequests() {
        return Stream.of(
                new CreateCouponRequestDto("A".repeat(21), new BigDecimal("12.00"), new BigDecimal("20.00"), "code too long"),
                new CreateCouponRequestDto("CODE", new BigDecimal("-1.00"), new BigDecimal("20.00"), "negative discount"),
                new CreateCouponRequestDto("CODE", new BigDecimal("0.00"), new BigDecimal("20.00"), "zero discount"),
                new CreateCouponRequestDto("CODE", new BigDecimal("12.00"), new BigDecimal("-1.00"), "negative basket")
        );
    }

    @Test
    void testApplyCoupon() throws Exception {
        var request = TestObjects.requests().validApplication();
        var coupon = TestObjects.coupons().COUPON_12_20();
        when(couponService.applyCoupon(any(Basket.class), anyString()))
                .thenReturn(new ApplicationResult(request.basket().toBasket(), coupon));

        this.mockMvc
                .perform(post("/api/coupons/applications")
                        .content(objectMapper.writeValueAsString(request))
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("appliedDiscount")));
    }

    @Test
    void testApplyCouponWithNotExistingCode() throws Exception {
        var request = TestObjects.requests().invalidApplicationOfNotExistingCode();
        when(couponService.applyCoupon(any(Basket.class), anyString()))
                .thenThrow(new CouponCodeNotFoundException("Coupon-Code NON_EXISTING_CODE not found."));

        this.mockMvc
                .perform(post("/api/coupons/applications")
                        .content(objectMapper.writeValueAsString(request))
                        .contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                )
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    void testGetCouponApplicationsWithInvalidCodeLength() throws Exception {
        this.mockMvc
                .perform(get("/api/coupons/{code}/applications", "AAAAAAAAAAAAAAAAAAAAA"))
                .andDo(print())
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGetCouponApplications() throws Exception {
        var couponCode = "CODE_12_20";
        when(couponService.getApplications(couponCode))
                .thenReturn(new CouponApplications(couponCode, List.of()));

        this.mockMvc
                .perform(get("/api/coupons/{code}/applications", couponCode))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("couponCode")));
    }

    @Test
    void testGetCouponApplicationsWithNotExistingCode() throws Exception {
        when(couponService.getApplications(anyString()))
                .thenThrow(new CouponCodeNotFoundException("Coupon-Code NON_EXISTING not found."));

        this.mockMvc
                .perform(get("/api/coupons/{code}/applications", "NON_EXISTING"))
                .andDo(print())
                .andExpect(status().isNotFound());
    }
}
