package com.smartpark.module.reservation.controller;

import com.smartpark.common.api.Result;
import com.smartpark.module.reservation.entity.Reservation;
import com.smartpark.module.reservation.service.ReservationService;
import com.smartpark.security.UserContext;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping("/api/mp/reservations")
    public Result<Reservation> create(@RequestBody CreateReservationReq req) {
        return Result.ok(reservationService.createReservation(
                UserContext.getUserId(),
                req.getLotId(),
                req.getSpaceId(),
                req.getPlateNumber(),
                req.getVehicleId(),
                req.getArriveTime()
        ));
    }

    @GetMapping("/api/mp/reservations")
    public Result<List<Reservation>> myReservations(@RequestParam(required = false) String status) {
        return Result.ok(reservationService.listUserReservations(UserContext.getUserId(), status));
    }

    @PutMapping("/api/mp/reservations/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        reservationService.cancelReservation(UserContext.getUserId(), id, false);
        return Result.ok();
    }

    @GetMapping("/api/admin/reservations")
    public Result<List<Reservation>> adminList(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String plateNumber) {
        return Result.ok(reservationService.listAllReservations(status, plateNumber));
    }

    @PutMapping("/api/admin/reservations/{id}/cancel")
    public Result<Void> adminCancel(@PathVariable Long id) {
        reservationService.cancelReservation(UserContext.getUserId(), id, true);
        return Result.ok();
    }

    @Data
    public static class CreateReservationReq {
        private Long lotId;
        private Long spaceId;
        private Long vehicleId;
        private String plateNumber;
        private LocalDateTime arriveTime;
    }
}
