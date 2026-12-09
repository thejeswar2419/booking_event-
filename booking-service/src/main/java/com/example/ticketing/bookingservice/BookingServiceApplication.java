package com.example.ticketing.bookingservice;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@EnableFeignClients
@SpringBootApplication
public class BookingServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(BookingServiceApplication.class, args);
    }

    @Bean
    RequestInterceptor internalTokenInterceptor(
            @Value("${internal.service-token:eventdesk-internal-service-secret-2026}") String internalToken) {
        return template -> template.header("X-Internal-Token", internalToken);
    }
}
