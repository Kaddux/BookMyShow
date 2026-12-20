package com.pm.bookmyshow.schedulers;

import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.repository.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class MarkRegistrationExpired {

    private final RegistrationRepository registrationRepository;

    @Scheduled(fixedDelayString = "${registration.expiry-sweep-ms:60000}")
    @Transactional
    public void expiryScheduler() {

        registrationRepository.markExpired(
                RegistrationStatus.PENDING,
                RegistrationStatus.EXPIRED,
                LocalDateTime.now());
    }
}
