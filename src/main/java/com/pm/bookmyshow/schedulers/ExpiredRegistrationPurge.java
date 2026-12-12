package com.pm.bookmyshow.schedulers;

import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.repository.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class ExpiredRegistrationPurge {

    private final RegistrationRepository registrationRepository;
    private final CacheManager cacheManager;

    @Scheduled(fixedDelayString = "${registration.expiry-sweep-ms:60000}")
    @Transactional
    public void expiryScheduler() {

        int changed = registrationRepository.markExpired(
                RegistrationStatus.PENDING,
                RegistrationStatus.EXPIRED,
                LocalDateTime.now());

        if (changed == 0) {
            return;
        }

        Cache paged = cacheManager.getCache("registrations_paged");
        if (paged != null) {
            paged.clear();
        }

    }
}
