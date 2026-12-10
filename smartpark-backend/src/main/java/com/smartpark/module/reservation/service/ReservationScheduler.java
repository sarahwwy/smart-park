package com.smartpark.module.reservation.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationScheduler {

    private final ReservationService reservationService;

    @Scheduled(fixedDelay = 60000)
    public void runScan() {
        int[] counts = reservationService.scanWarningsAndReleaseExpired();
        if (counts[0] > 0 || counts[1] > 0) {
            log.info("Reservation scan finished: warned={}, expiredReleased={}", counts[0], counts[1]);
        }
    }
}
