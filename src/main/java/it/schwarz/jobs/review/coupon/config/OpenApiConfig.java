package it.schwarz.jobs.review.coupon.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI couponServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Coupon Service API")
                        .description("API for managing and applying discount coupons")
                        .version("0.0.1"));
    }
}
