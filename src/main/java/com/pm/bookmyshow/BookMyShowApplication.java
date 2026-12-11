package com.pm.bookmyshow;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@EnableCaching
@EnableScheduling
public class BookMyShowApplication {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
        System.setProperty("user.timezone", "Asia/Kolkata");
        SpringApplication.run(BookMyShowApplication.class, args);
    }
    @Bean
    ApplicationRunner cacheDiagnostic(CacheManager cacheManager) {
        return args -> {
            System.out.println("CacheManager: " + cacheManager.getClass().getName());

            Cache cache = cacheManager.getCache("events");
            System.out.println("Cache implementation: " + cache.getClass().getName());
        };
    }


}
